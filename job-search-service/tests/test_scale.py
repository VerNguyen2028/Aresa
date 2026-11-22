"""Exercises the ANN index branch; not a one-million-job performance claim."""
import os
import hashlib
import math
from types import SimpleNamespace

import pytest

from app.config import Settings
from app.domain.model import CatalogEntry
from app.adapters.outbound.lance_index import SearchRepository


@pytest.mark.scale
@pytest.mark.skipif(os.environ.get("RUN_SCALE_TESTS") != "1", reason="Opt-in 10000-document ANN construction")
def test_ann_index_build_and_prefilter_at_ten_thousand_jobs(tmp_path):
    class Vectors:
        dimensions = 3
        fingerprint = "synthetic-test-index-mechanics-only"

        def documents(self, texts):
            vectors = []
            for text in texts:
                digest = hashlib.sha256(text.encode()).digest()
                vector = [int.from_bytes(digest[i:i+4], "little") / 2**31 - 1 for i in (0, 4, 8)]
                norm = math.sqrt(sum(value * value for value in vector))
                vectors.append([value / norm for value in vector])
            return vectors

        def query(self, text):
            return [1., 0., 0.]

    template = {"id": "", "title": "", "company": "Demo", "location": "Đà Nẵng", "salary": "",
                "mode": "Onsite", "level": "", "skills": ["Java"], "description": "API development", "demo": True}

    def entries():
        for i in range(10000):
            job = {**template, "id": f"job-{i:05}", "title": f"Developer {i:05}", "mode": "Onsite" if i % 2 else "Remote"}
            yield CatalogEntry.model_validate({"job": job, "keywords": [], "published": True})

    settings = Settings(_env_file=None, index_path=tmp_path / "scale", embedding_enabled=False)
    # A PostgreSQL catalog has unique primary keys, allowing the append ingest path.
    settings = settings.model_copy(update={"catalog_source": "postgres"})
    index = SearchRepository.build(settings, SimpleNamespace(entries=entries), Vectors())
    assert index.table.count_rows() == 10000
    assert any(item.columns == ["vector"] for item in index.table.list_indices())
    rows = index.semantic("java", "da nang", "Onsite", 20)
    assert len(rows) == 20
    jobs = index.find_by_ids([row["id"] for row in rows])
    assert all(job.mode == "Onsite" for job in jobs)
    assert not index.semantic("java", "Hà Nội", "Onsite", 20)
