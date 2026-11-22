"""Local multilingual E5 embeddings, shared by document indexing and queries."""

from __future__ import annotations

from collections import OrderedDict
from hashlib import sha256
import json
import math
from threading import RLock
from typing import TYPE_CHECKING

import torch
from sentence_transformers import SentenceTransformer

if TYPE_CHECKING:
    from app.config import Settings


class EmbeddingService:
    def __init__(self, settings: Settings):
        torch.set_num_threads(settings.embedding_threads)
        self._batch_size = settings.embedding_batch_size
        self._lock = RLock()
        self._queries: OrderedDict[str, tuple[float, ...]] = OrderedDict()
        self._model = SentenceTransformer(
            settings.embedding_model,
            revision=settings.embedding_revision or None,
            cache_folder=str(settings.embedding_cache_path),
            device=settings.embedding_device,
            trust_remote_code=False,
        )
        self._model.max_seq_length = 512
        self.dimensions = self._model.get_embedding_dimension()
        if not isinstance(self.dimensions, int) or self.dimensions < 1:
            raise ValueError("Embedding model must declare its vector dimensions")
        resolved_revision = settings.embedding_revision
        first_module = self._model._first_module()
        config = getattr(getattr(first_module, "auto_model", None), "config", None)
        resolved_revision = getattr(config, "_commit_hash", None) or resolved_revision
        self.fingerprint = sha256(json.dumps({
            "model": settings.embedding_model,
            "revision": resolved_revision or "unversioned",
            "dimensions": self.dimensions,
            "max_tokens": 512,
            "query_prefix": "query: ",
            "document_prefix": "passage: ",
            "normalized": True,
        }, sort_keys=True).encode()).hexdigest()

    def documents(self, texts: list[str]) -> list[list[float]]:
        if not texts:
            return []
        with self._lock:
            return self._encode(texts, "passage: ")

    def query(self, text: str) -> list[float]:
        if not isinstance(text, str) or not text.strip():
            raise ValueError("Embedding input must be nonempty text")
        with self._lock:
            cached = self._queries.get(text)
            if cached is not None:
                self._queries.move_to_end(text)
                return list(cached)
            vector = self._encode([text], "query: ")[0]
            self._queries[text] = tuple(vector)
            if len(self._queries) > 256:
                self._queries.popitem(last=False)
            return vector

    def _encode(self, texts: list[str], prefix: str) -> list[list[float]]:
        if any(not isinstance(text, str) or not text.strip() for text in texts):
            raise ValueError("Embedding input must be nonempty text")
        output = self._model.encode(
            [prefix + text for text in texts],
            batch_size=self._batch_size,
            normalize_embeddings=True,
            convert_to_numpy=True,
            show_progress_bar=False,
        )
        vectors = output.tolist()
        if len(vectors) != len(texts):
            raise ValueError("Embedding model returned an unexpected batch length")
        for vector in vectors:
            if len(vector) != self.dimensions or any(not math.isfinite(v) for v in vector):
                raise ValueError("Embedding model returned invalid vector values or dimensions")
            norm = math.sqrt(math.fsum(v * v for v in vector))
            if not math.isfinite(norm) or norm <= 0:
                raise ValueError("Embedding model returned a zero or invalid vector")
            # Normalize again at this boundary instead of trusting a backend option.
            for i, value in enumerate(vector):
                vector[i] = float(value / norm)
        return vectors
