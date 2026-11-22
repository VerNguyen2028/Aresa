"""Contracts for the search use cases and their outbound dependencies."""

from collections.abc import Iterator
from typing import NotRequired, Protocol, TypedDict

from app.application.dto import SearchResponse, SuggestionsResponse
from app.domain.model import CatalogEntry, Job


class SearchUseCases(Protocol):
    @property
    def mode(self) -> str: ...

    def check_index(self) -> None: ...

    def search(self, q: str = "", location: str = "", mode: str = "",
               page: int = 0, size: int = 10, cursor: str = "") -> SearchResponse: ...

    def suggest(self, q: str, limit: int = 6) -> SuggestionsResponse: ...

    def find_by_id(self, job_id: str) -> Job | None: ...


class RankedCandidate(TypedDict):
    id: str
    sort_title: str
    exact: NotRequired[bool]


class SearchIndex(Protocol):
    @property
    def generation(self) -> str: ...

    def check_available(self) -> None: ...

    def browse(self, location: str, mode: str, page: int, size: int,
               after_key: str | None = None) -> tuple[list[Job], int, str | None]: ...

    def lexical(self, q: str, location: str, mode: str, limit: int,
                suggestions: bool = False) -> list[RankedCandidate]: ...

    def semantic(self, q: str, location: str, mode: str, limit: int) -> list[RankedCandidate]: ...

    def find_by_ids(self, ids: list[str]) -> list[Job]: ...

    def find_by_id(self, job_id: str) -> Job | None: ...


class RankingPolicy(Protocol):
    embedding_enabled: bool
    hybrid_candidates: int
    rrf_k: int
    search_result_cache_bytes: int
    search_suggestion_cache_bytes: int


class CatalogSource(Protocol):
    def entries(self) -> Iterator[CatalogEntry]: ...


class EmbeddingModel(Protocol):
    @property
    def dimensions(self) -> int: ...

    @property
    def fingerprint(self) -> str: ...

    def documents(self, texts: list[str]) -> list[list[float]]: ...

    def query(self, text: str) -> list[float]: ...
