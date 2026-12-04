"""Immutable, disk-backed BM25/vector snapshots; PostgreSQL stays the source of truth."""

import hashlib
import json
import math
import os
import uuid

import lancedb
import pyarrow as pa
from lancedb.index import BTree, FTS, HnswSq
from lancedb.query import BooleanQuery, ColumnOrdering, MatchQuery, Occur

from app.application.ports import CatalogSource, EmbeddingModel
from app.config import Settings
from app.domain.model import Job
from app.domain.text import document_text, normalize

FIELDS = {"title_text": 12, "skills_text": 8, "keywords_text": 5,
          "company_text": 3, "location_text": 2, "description_text": 1}
SCHEMA_VERSION = 2


def literal(value: str) -> str:
    return "'" + value.replace("'", "''") + "'"


def filters(location: str, mode: str) -> str:
    clauses = [f"location_norm LIKE {literal('%' + token + '%')}" for token in normalize(location).split()]
    if mode:
        clauses.append(f"mode_norm = {literal(mode.casefold())}")
    return " AND ".join(clauses) or "true"


class SearchRepository:
    def __init__(self, settings: Settings, embedding: EmbeddingModel | None = None):
        self.settings = settings
        self.embedding = embedding
        self.db = lancedb.connect(str(settings.index_path))
        manifest = json.loads((settings.index_path / "manifest.json").read_text(encoding="utf-8"))
        expected = embedding.fingerprint if embedding else "lexical"
        if (manifest["schema"] != SCHEMA_VERSION or manifest["embedding"] != expected
                or manifest["source"] != settings.source_identity):
            raise RuntimeError("Search snapshot configuration changed; run python -m app.indexer")
        self.generation = manifest["table"]
        self.catalog_digest = manifest.get("catalog_digest")
        self.table = self.db.open_table(self.generation)

    def check_available(self) -> None:
        self.table.count_rows()

    @classmethod
    def build(cls, settings: Settings, catalog: CatalogSource, embedding: EmbeddingModel | None = None):
        settings.index_path.mkdir(parents=True, exist_ok=True)
        db = lancedb.connect(str(settings.index_path))
        generation = "jobs_" + uuid.uuid4().hex
        manifest_path = settings.index_path / "manifest.json"
        fingerprint = embedding.fingerprint if embedding else "lexical"
        previous = None
        if manifest_path.exists():
            old = json.loads(manifest_path.read_text(encoding="utf-8"))
            if old["schema"] == SCHEMA_VERSION and old["embedding"] == fingerprint:
                previous = db.open_table(old["table"])
        columns = [pa.field(name, pa.string(), nullable=False) for name in
                   ["id", "sort_title", "sort_published", "payload", "source_hash", "location_norm", "mode_norm", "prefix_text", *FIELDS]]
        if embedding:
            columns.append(pa.field("vector", pa.list_(pa.float32(), embedding.dimensions), nullable=False))
        schema = pa.schema(columns)
        table = db.create_table(generation, schema=schema)
        pending = {}

        def flush():
            if not pending:
                return
            entries = list(pending.values())
            texts = [document_text(entry) for entry in entries]
            hashes = [hashlib.sha256(text.encode()).hexdigest() for text in texts]
            reusable = {}
            if previous is not None and embedding:
                ids = ",".join(literal(entry.job.id) for entry in entries)
                reusable = {row["id"]: row for row in previous.search().where(f"id IN ({ids})")
                            .select(["id", "source_hash", "vector"]).limit(len(entries)).to_list()}
            missing = [i for i, entry in enumerate(entries)
                       if entry.job.id not in reusable or reusable[entry.job.id]["source_hash"] != hashes[i]]
            generated = iter(embedding.documents([texts[i] for i in missing])) if embedding else iter(())
            missing = set(missing)
            records = []
            for i, entry in enumerate(entries):
                job = entry.job
                values = [job.title, " ".join(job.skills), " ".join(entry.keywords),
                          job.company, job.location, job.description]
                record = dict(zip(FIELDS, map(normalize, values)))
                words = set(" ".join(record[name] for name in list(FIELDS)[:5]).split())
                prefixes = {word[:n] for word in words for n in range(1, min(len(word), 24) + 1)}
                record.update(id=job.id, sort_title=normalize(job.title), sort_published=job.publishedAt or "",
                              payload=job.model_dump_json(),
                              source_hash=hashes[i], location_norm=normalize(job.location),
                              mode_norm=job.mode.casefold(), prefix_text=" ".join(sorted(prefixes)))
                if embedding:
                    record["vector"] = next(generated) if i in missing else reusable[job.id]["vector"]
                records.append(record)
            if settings.catalog_source == "postgres":
                # PostgreSQL guarantees uniqueness through the source primary key.
                table.add(records)
            else:
                table.merge_insert("id").when_matched_update_all().when_not_matched_insert_all().execute(records)
            pending.clear()

        # Readers keep their old snapshot if parsing, inference or indexing fails.
        catalog_digest = hashlib.sha256()
        for entry in catalog.entries():
            catalog_digest.update(entry.model_dump_json().encode("utf-8") + b"\n")
            if not entry.published:
                flush()
                table.delete(f"id = {literal(entry.job.id)}")
            else:
                pending[entry.job.id] = entry
                if len(pending) >= settings.index_batch_size:
                    flush()
        flush()
        for field in [*FIELDS, "prefix_text"]:
            table.create_index(field, config=FTS(stem=False, remove_stop_words=False,
                                                ascii_folding=False, max_token_length=256))
        for field in ["id", "sort_title", "mode_norm"]:
            table.create_index(field, config=BTree())
        count = table.count_rows()
        if embedding and count >= 10_000:
            table.create_index("vector", config=HnswSq(distance_type="cosine",
                               num_partitions=min(256, count // 256, max(1, int(math.sqrt(count))))), replace=True)
        manifest = {"schema": SCHEMA_VERSION, "table": generation, "embedding": fingerprint,
                    "source": settings.source_identity, "count": count,
                    "catalog_digest": catalog_digest.hexdigest()}
        temporary = settings.index_path / ("manifest-" + uuid.uuid4().hex + ".tmp")
        temporary.write_text(json.dumps(manifest), encoding="utf-8")
        os.replace(temporary, manifest_path)
        return cls(settings, embedding)

    def lexical(self, q, location, mode, limit, suggestions=False):
        normalized = normalize(q)
        if not normalized or not self.table.count_rows():
            return []
        tokens = normalized.split()

        def query(fuzzy=False):
            required = []
            for i, token in enumerate(tokens):
                alternatives = []
                for name, weight in FIELDS.items():
                    if suggestions and name == "description_text":
                        continue
                    distance = (2 if len(token) >= 8 else 1) if fuzzy and 4 <= len(token) <= 32 else 0
                    alternatives.append((Occur.SHOULD, MatchQuery(token, name, boost=float(weight),
                                         fuzziness=distance, max_expansions=32, prefix_length=1 if distance else 0)))
                if i == len(tokens) - 1 and len(token) <= 24:
                    alternatives.append((Occur.SHOULD, MatchQuery(token, "prefix_text", boost=0.8)))
                required.append((Occur.MUST, BooleanQuery(alternatives)))
            return BooleanQuery(required)

        def execute(fuzzy=False):
            return self.table.search(query(fuzzy), query_type="fts").where(filters(location, mode), prefilter=True) \
                .select(["id", "sort_title", "_score"]).limit(limit).to_list()

        rows = execute()
        if not rows and any(4 <= len(token) <= 32 for token in tokens):
            rows = execute(True)
        for row in rows:
            row["exact"] = row["sort_title"] == normalized
        return sorted(rows, key=lambda row: (not row["exact"],
                      not (suggestions and row["sort_title"].startswith(normalized)),
                      len(row["sort_title"]) if suggestions and row["sort_title"].startswith(normalized) else 0,
                      -row["_score"], row["sort_title"], row["id"]))

    def semantic(self, q, location, mode, limit):
        if self.embedding is None or not self.table.count_rows():
            return []
        # Career context disambiguates short queries without maintaining a per-industry synonym list.
        vector = self.embedding.query(f"Find jobs related to {q}")
        return self.table.search(vector, query_type="vector").distance_type("cosine") \
            .where(filters(location, mode), prefilter=True).select(["id", "sort_title", "_distance"]) \
            .refine_factor(2).limit(limit).to_list()

    def find_by_ids(self, ids):
        if not ids:
            return []
        clause = "id IN (" + ",".join(literal(value) for value in ids) + ")"
        rows = self.table.search().where(clause).select(["id", "payload"]).limit(len(ids)).to_list()
        jobs = {row["id"]: Job.model_validate_json(row["payload"]) for row in rows}
        return [jobs[value] for value in ids if value in jobs]

    def find_by_id(self, job_id):
        return next(iter(self.find_by_ids([job_id])), None)

    def browse(self, location, mode, page, size, after_key=None):
        predicate = filters(location, mode)
        total = self.table.count_rows(predicate)
        offset = page * size if after_key is None else 0
        if after_key is not None:
            published, title, job_id = map(literal, json.loads(after_key))
            predicate += (f" AND (sort_published < {published} OR (sort_published = {published} AND "
                          f"(sort_title > {title} OR (sort_title = {title} AND id > {job_id}))))")
        if page * size >= total:
            return [], total, None
        if offset > 10_000:
            raise ValueError("Use nextCursor to continue beyond 10000 results")
        rows = self.table.search().where(predicate).order_by([
                    ColumnOrdering(column_name="sort_published", ascending=False),
                    ColumnOrdering(column_name="sort_title"), ColumnOrdering(column_name="id")
                    ]).select(["id", "sort_published", "sort_title", "payload"]) \
                    .offset(offset).limit(size).to_list()
        key = json.dumps([rows[-1]["sort_published"], rows[-1]["sort_title"], rows[-1]["id"]],
                         ensure_ascii=False) if rows else None
        return [Job.model_validate_json(row["payload"]) for row in rows], total, key
