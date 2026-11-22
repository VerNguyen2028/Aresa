import json
from types import SimpleNamespace

import pytest

from app.config import Settings
from app.domain.model import CatalogEntry
from app.adapters.outbound.catalog import CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository
from app.domain.text import normalize


@pytest.fixture
def settings(tmp_path):
    return Settings(_env_file=None, index_path=tmp_path / "index", embedding_enabled=False)


@pytest.fixture
def index(settings):
    return SearchRepository.build(settings, CatalogRepository(settings))


def ids(rows):
    return [row["id"] for row in rows]


@pytest.mark.parametrize("q,expected", [("Front", "j1"), ("frontebd", "j1"),
    ("LẬP TRÌNH VIÊN JAVA", "j-demo-java"), ("C++", "j-demo-cpp"),
    ("C#", "j-demo-dotnet"), (".NET", "j-demo-dotnet")])
def test_lexical_prefix_typo_accents_and_symbols(index, q, expected):
    rows = index.lexical(q, "", "", 20, suggestions=True)
    assert rows[0]["id"] == expected
    if q in ("C++", "C#"):
        assert ids(rows) == [expected]


def test_filters_and_query_tokens_are_not_raw_sql(index):
    assert "j4" in ids(index.lexical("lumi java spring", "da nang", "Onsite", 20))
    assert not index.lexical("java impossiblewordxyz", "", "", 20)
    assert not index.lexical("java", "Ha Noi' OR true --", "", 20)
    assert index.find_by_id("missing' OR true --") is None
    assert index.find_by_id("j5") is None
    assert index.find_by_id("j-closed") is None
    assert index.find_by_id("j1").title == "Frontend Developer"


def test_browse_stable_keyset_and_ordered_hydration(index):
    expected = index.browse("", "", 0, 50)[0]
    actual, key, page = [], None, 0
    while True:
        rows, total, key = index.browse("", "", page, 3, key)
        actual.extend(rows)
        if len(actual) >= total:
            break
        page += 1
    assert len(actual) == 14
    assert actual == expected
    assert index.browse("", "", 2**63 - 1, 50) == ([], 14, None)
    assert [job.id for job in index.find_by_ids(["j3", "j1"])] == ["j3", "j1"]


def test_failed_rebuild_preserves_old_manifest_and_snapshot(settings, index):
    manifest = (settings.index_path / "manifest.json").read_text()
    def bad_source():
        yield next(CatalogRepository(settings).entries())
        raise RuntimeError("source failed")
    with pytest.raises(RuntimeError, match="source failed"):
        SearchRepository.build(settings, SimpleNamespace(entries=bad_source))
    assert (settings.index_path / "manifest.json").read_text() == manifest
    assert SearchRepository(settings).find_by_id("j1") is not None


class StubVectors:
    # Deterministic vectors test index mechanics only; real-model relevance has its own test.
    dimensions = 3
    fingerprint = "test-model-v1"

    def __init__(self):
        self.encoded = 0

    def documents(self, texts):
        self.encoded += len(texts)
        return [[1., 0., 0.] if "object oriented" in text else [0., 1., 0.] for text in texts]

    def query(self, text):
        return [1., 0., 0.]


def test_vector_prefilter_and_reuse_and_model_mismatch(settings):
    vectors = StubVectors()
    records = []
    for job_id, title, mode, public in [("a", "object oriented developer", "Remote", True),
                                      ("b", "Warehouse worker", "Onsite", True),
                                      ("c", "object oriented draft", "Remote", False)]:
        records.append(CatalogEntry.model_validate({"job": {"id": job_id, "title": title, "company": "Demo",
            "location": "Đà Nẵng", "salary": "", "mode": mode, "level": "", "skills": [],
            "description": "", "demo": True}, "keywords": [], "published": public}))
    catalog = SimpleNamespace(entries=lambda: iter(records))
    index = SearchRepository.build(settings, catalog, vectors)
    assert ids(index.semantic("OOP", "", "", 2))[0] == "a"
    assert ids(index.semantic("OOP", "", "Onsite", 2)) == ["b"]
    assert not index.semantic("OOP", "Hà Nội", "", 2)
    assert vectors.encoded == 2
    SearchRepository.build(settings, catalog, vectors)
    assert vectors.encoded == 2
    vectors.fingerprint = "another-model"
    with pytest.raises(RuntimeError, match="configuration changed"):
        SearchRepository(settings, vectors)


def test_duplicate_updates_and_unpublish(settings):
    records = list(CatalogRepository(settings).entries())
    first = records[0]
    replacement = first.model_copy(update={"job": first.job.model_copy(update={"title": "Changed title"})})
    index = SearchRepository.build(settings, SimpleNamespace(entries=lambda: iter([first, replacement])))
    assert index.table.count_rows() == 1
    assert index.find_by_id(first.job.id).title == "Changed title"
    removed = replacement.model_copy(update={"published": False})
    index = SearchRepository.build(settings, SimpleNamespace(entries=lambda: iter([first, removed])))
    assert index.table.count_rows() == 0
    assert not index.lexical("java", "", "", 5)


def test_snapshot_identity_matches_source(settings, index):
    settings.catalog_path = settings.catalog_path.with_name("different.json")
    with pytest.raises(RuntimeError, match="configuration changed"):
        SearchRepository(settings)
