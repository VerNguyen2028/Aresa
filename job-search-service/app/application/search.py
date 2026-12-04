"""Bounded hybrid retrieval, rank fusion, and signed pagination."""

import base64
import hashlib
import hmac
import json
import secrets
from dataclasses import dataclass
from threading import Condition

from cachetools import TTLCache

from app.application.dto import SearchResponse, Suggestion, SuggestionsResponse
from app.application.ports import RankingPolicy, SearchIndex
from app.domain.model import Job
from app.domain.text import normalize


class SearchInputError(ValueError):
    pass


class SearchUnavailable(RuntimeError):
    pass


@dataclass(frozen=True)
class RankedResults:
    ids: tuple[str, ...]
    digest: str
    weight: int


class SearchService:
    def __init__(self, repository: SearchIndex, settings: RankingPolicy):
        self.repository = repository
        self.settings = settings
        self._secret = secrets.token_bytes(32)
        self._condition = Condition()
        self._pending = set()
        self._ranked = TTLCache(maxsize=settings.search_result_cache_bytes, ttl=300,
                                getsizeof=lambda result: result.weight)
        self._suggestions = TTLCache(maxsize=settings.search_suggestion_cache_bytes, ttl=300,
                                     getsizeof=lambda result: 256 + len(result.model_dump_json().encode("utf-8")))

    @property
    def mode(self):
        return "hybrid" if self.settings.embedding_enabled else "lexical"

    def check_index(self) -> None:
        try:
            self.repository.check_available()
        except Exception as error:
            raise SearchUnavailable("Search index is temporarily unavailable") from error

    def search(self, q="", location="", mode="", page=0, size=10, cursor="") -> SearchResponse:
        if len(q) > 120 or len(location) > 80 or len(cursor) > 1024 or page < 0 or not 1 <= size <= 50:
            raise SearchInputError("Invalid search parameters")
        if mode.casefold() not in {"", "hybrid", "onsite", "remote"}:
            raise SearchInputError("Invalid work mode")
        q, location, mode = q.strip(), location.strip(), mode.casefold()
        binding = [q.casefold(), location.casefold(), mode, size]
        state = self._decode(cursor, binding) if cursor else None
        if state is not None:
            page = state["p"]
        try:
            if location and not normalize(location):
                return SearchResponse(query=q, items=[], total=0, page=page, size=size,
                                      totalPages=0, nextCursor=None, searchMode=self.mode if q else "browse",
                                      totalRelation="candidate_window" if q else "eq")
            if not q:
                after_key = None
                if state:
                    previous = self.repository.find_by_id(state["a"])
                    if previous is None:
                        raise SearchInputError("Invalid, stale, or mismatched search cursor")
                    after_key = json.dumps([previous.publishedAt or "", normalize(previous.title), previous.id])
                items, total, last = self.repository.browse(location, mode, page, size,
                                                           after_key=after_key)
                total_pages = (total + size - 1) // size
                next_cursor = self._encode(binding, page + 1, after=items[-1].id) if items and page + 1 < total_pages else None
                return SearchResponse(query=q, items=items, total=total, page=page, size=size,
                                      totalPages=total_pages, nextCursor=next_cursor,
                                      searchMode="browse", totalRelation="eq")
            if not any(character.isalnum() for character in normalize(q)):
                ranked = RankedResults((), self._digest(()), 256)
            else:
                key = tuple(binding[:3])
                ranked = self._cached(self._ranked, "rank", key, lambda: self._retrieve(q, location, mode))
            if state is not None and state["r"] != ranked.digest:
                raise SearchInputError("Search results changed; restart pagination")
            total = len(ranked.ids)
            total_pages = (total + size - 1) // size
            if page >= total_pages:
                ids = ()
            else:
                if not state and page * size > 10_000:
                    raise SearchInputError("Use nextCursor beyond 10000 results")
                ids = ranked.ids[page * size:(page + 1) * size]
            items = self.repository.find_by_ids(list(ids)) if ids else []
            if len(items) != len(ids):
                raise SearchUnavailable("Search snapshot changed")
            next_cursor = self._encode(binding, page + 1, digest=ranked.digest) if page + 1 < total_pages else None
            return SearchResponse(query=q, items=items, total=total, page=page, size=size,
                                  totalPages=total_pages, nextCursor=next_cursor,
                                  searchMode=self.mode, totalRelation="candidate_window")
        except (SearchInputError, SearchUnavailable):
            raise
        except Exception as error:
            raise SearchUnavailable("Search index is temporarily unavailable") from error

    def _retrieve(self, q, location, mode):
        limit = self.settings.hybrid_candidates
        lexical = self.repository.lexical(q, location, mode, limit)
        semantic = self.repository.semantic(q, location, mode, limit) if self.settings.embedding_enabled else []
        scores, titles, exact = {}, {}, set()
        for channel in (lexical, semantic):
            seen = set()
            for row in channel:
                job_id = row["id"]
                if job_id in seen:
                    continue
                seen.add(job_id)
                scores[job_id] = scores.get(job_id, 0.0) + 1.0 / (self.settings.rrf_k + len(seen))
                titles[job_id] = row["sort_title"]
                if row.get("exact"):
                    exact.add(job_id)
        ids = tuple(sorted(scores, key=lambda job_id: (job_id not in exact, -scores[job_id], titles[job_id], job_id)))
        return RankedResults(ids, self._digest(ids), 512 + len(q.encode("utf-8")) + len(location.encode("utf-8"))
                             + sum(96 + len(job_id.encode("utf-8")) for job_id in ids))

    def suggest(self, q, limit=6) -> SuggestionsResponse:
        if len(q) > 120 or not 1 <= limit <= 20:
            raise SearchInputError("Invalid suggestion parameters")
        q = q.strip()
        if not any(character.isalnum() for character in normalize(q)):
            return SuggestionsResponse(query=q, suggestions=[])

        def load():
            rows = self.repository.lexical(q, "", "", limit, suggestions=True)
            jobs = self.repository.find_by_ids(list(dict.fromkeys(row["id"] for row in rows)))
            return SuggestionsResponse(query=q, suggestions=[Suggestion.model_validate(job.model_dump()) for job in jobs])

        try:
            result = self._cached(self._suggestions, "suggest", (q.casefold(), limit), load)
            return result.model_copy(update={"query": q})
        except Exception as error:
            raise SearchUnavailable("Search suggestions are temporarily unavailable") from error

    def find_by_id(self, job_id: str) -> Job | None:
        try:
            return self.repository.find_by_id(job_id)
        except Exception as error:
            raise SearchUnavailable("Search index is temporarily unavailable") from error

    def _cached(self, cache, namespace, key, load):
        pending_key = (namespace, key)
        with self._condition:
            while pending_key in self._pending:
                self._condition.wait()
            if key in cache:
                return cache[key]
            self._pending.add(pending_key)
        try:
            value = load()
            with self._condition:
                if cache.getsizeof(value) <= cache.maxsize:
                    cache[key] = value
            return value
        finally:
            with self._condition:
                self._pending.remove(pending_key)
                self._condition.notify_all()

    @staticmethod
    def _digest(ids):
        return hashlib.sha256(json.dumps(ids, ensure_ascii=False).encode("utf-8")).hexdigest()

    def _encode(self, binding, page, after=None, digest=None):
        payload = json.dumps({"v": 1, "g": self.repository.generation, "b": self._digest(binding),
                              "p": page, "a": after, "r": digest}, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
        signed = payload + hmac.digest(self._secret, payload, "sha256")
        return base64.urlsafe_b64encode(signed).rstrip(b"=").decode("ascii")

    def _decode(self, cursor, binding):
        try:
            raw = base64.b64decode(cursor + "=" * (-len(cursor) % 4), altchars=b"-_", validate=True)
            if base64.urlsafe_b64encode(raw).rstrip(b"=").decode("ascii") != cursor or len(raw) <= 32:
                raise ValueError()
            payload, signature = raw[:-32], raw[-32:]
            if not hmac.compare_digest(hmac.digest(self._secret, payload, "sha256"), signature):
                raise ValueError()
            state = json.loads(payload)
            if state["v"] != 1 or state["g"] != self.repository.generation or state["b"] != self._digest(binding):
                raise ValueError()
            if type(state["p"]) is not int or state["p"] < 1:
                raise ValueError()
            if binding[0]:
                if state["a"] is not None or not isinstance(state["r"], str):
                    raise ValueError()
            elif not isinstance(state["a"], str) or state["r"] is not None:
                raise ValueError()
            return state
        except (ValueError, KeyError, TypeError) as error:
            raise SearchInputError("Invalid, stale, or mismatched search cursor") from error
