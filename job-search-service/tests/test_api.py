import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from app.adapters.outbound.catalog import CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository
from app.application.search import SearchInputError, SearchService


@pytest.fixture(scope="module")
def service(tmp_path_factory):
    settings = Settings(_env_file=None, index_path=tmp_path_factory.mktemp("api-index"), embedding_enabled=False)
    repo = SearchRepository.build(settings, CatalogRepository(settings))
    return SearchService(repo, settings)


@pytest.fixture
def client(service):
    with TestClient(create_app(service.settings, service)) as client:
        yield client


def test_public_api_contract_and_suggestions(client):
    response = client.get("/api/v1/jobs", params={"q": "java"})
    assert response.status_code == 200
    body = response.json()
    assert body["searchMode"] == "lexical"
    assert body["totalRelation"] == "candidate_window"
    assert set(body) == {"query", "items", "total", "page", "size", "totalPages", "nextCursor", "searchMode", "totalRelation"}
    assert "j-demo-java" in [job["id"] for job in body["items"]]
    assert client.get("/api/v1/jobs/j1").json()["title"] == "Frontend Developer"
    suggestions = client.get("/api/v1/jobs/suggestions", params={"q": "fron", "limit": 2}).json()
    assert suggestions["suggestions"][0]["id"] == "j1"
    assert set(suggestions["suggestions"][0]) == {"id", "title", "company", "location"}
    assert client.get("/api/v1/health").json()["status"] == "UP"
    assert client.get("/").status_code == 200
    assert client.get("/docs").status_code == 200


def test_readiness_tracks_the_index_without_affecting_liveness(client, service, monkeypatch):
    path = "/api/v1/health/ready"
    response = client.get(path)
    assert response.status_code == 200
    assert response.json() == {"status": "UP", "service": "job-search-service", "searchMode": "lexical"}

    def unavailable():
        raise OSError("index file is unavailable")

    monkeypatch.setattr(service.repository, "check_available", unavailable)
    response = client.get(path)
    assert response.status_code == 503
    assert response.json() == {"status": "DOWN", "service": "job-search-service", "searchMode": "lexical"}
    assert client.get("/api/v1/health").json()["status"] == "UP"


@pytest.mark.parametrize("path,params", [
    ("jobs", {"q": "x" * 121}), ("jobs", {"location": "x" * 81}),
    ("jobs", {"mode": "Freelance"}), ("jobs", {"size": 0}), ("jobs", {"size": 51}),
    ("jobs", {"page": -1}), ("jobs", {"page": "not-number"}),
    ("jobs", {"page": 2**63}), ("jobs", {"cursor": "x" * 1025}),
    ("jobs/suggestions", {"q": "x" * 121}),
    ("jobs/suggestions", {"limit": 0}), ("jobs/suggestions", {"limit": 21}),
])
def test_invalid_parameters_are_400_problem_details(client, path, params):
    response = client.get("/api/v1/" + path, params=params)
    assert response.status_code == 400
    assert response.headers["content-type"] == "application/problem+json"


@pytest.mark.parametrize("job_id", ["j5", "j-closed", "missing"])
def test_unpublished_or_missing_details_are_404(client, job_id):
    assert client.get("/api/v1/jobs/" + job_id).status_code == 404


def test_filters_punctuation_and_huge_page(client):
    items = client.get("/api/v1/jobs", params={"mode": "rEmOtE"}).json()["items"]
    assert items and all(item["mode"] == "Remote" for item in items)
    assert not client.get("/api/v1/jobs", params={"q": "+++#"}).json()["items"]
    assert not client.get("/api/v1/jobs", params={"location": "!!!"}).json()["items"]
    assert not client.get("/api/v1/jobs", params={"page": 2**63 - 1}).json()["items"]


def test_browse_and_ranked_cursors_are_stable_and_bound(client):
    for q in ("", "developer"):
        expected = client.get("/api/v1/jobs", params={"q": q, "size": 50}).json()["items"]
        ids, cursor = [], ""
        while True:
            response = client.get("/api/v1/jobs", params={"q": q, "size": 3, "cursor": cursor})
            assert response.status_code == 200, response.text
            body = response.json()
            ids.extend(job["id"] for job in body["items"])
            cursor = body["nextCursor"]
            if not cursor:
                break
            assert len(cursor) <= 1024
            for changes in ({"q": "java"}, {"size": 4}, {"mode": "Remote"}, {"location": "ha noi"}):
                assert client.get("/api/v1/jobs", params={"q": q, "size": 3, "cursor": cursor, **changes}).status_code == 400
            assert client.get("/api/v1/jobs", params={"q": q, "size": 3, "cursor": "x" + cursor[1:]}).status_code == 400
        assert ids == [job["id"] for job in expected]
        assert len(ids) == len(set(ids))


def test_cors_and_no_credential_echo(client):
    assert client.get("/api/v1/jobs", headers={"Origin": "https://evil.example"}).status_code == 403
    response = client.get("/api/v1/jobs", headers={"Origin": "http://localhost:3000"})
    assert response.headers["access-control-allow-origin"] == "http://localhost:3000"
    assert client.options("/api/v1/jobs", headers={"Origin": "http://localhost:3000",
        "Access-Control-Request-Method": "GET"}).status_code == 200


def test_rrf_dedup_and_autocomplete_never_calls_embeddings(service, monkeypatch):
    repo = service.repository
    settings = service.settings.model_copy(update={"embedding_enabled": True})
    calls = []
    monkeypatch.setattr(repo, "lexical", lambda *a, **kw: [{"id": "j1", "sort_title": "a"}, {"id": "j2", "sort_title": "b"}])
    def semantic(*args):
        calls.append(args)
        return [{"id": "j2", "sort_title": "b"}, {"id": "j3", "sort_title": "c"}]
    monkeypatch.setattr(repo, "semantic", semantic)
    hybrid = SearchService(repo, settings)
    result = hybrid.search("test")
    assert [job.id for job in result.items] == ["j2", "j1", "j3"]
    assert result.total == 3 and result.searchMode == "hybrid"
    hybrid.search("test")
    assert len(calls) == 1
    hybrid.suggest("test")
    assert len(calls) == 1
    cursor = hybrid.search("test", size=1).nextCursor
    with pytest.raises(SearchInputError):
        SearchService(repo, settings).search("test", size=1, cursor=cursor)


def test_backend_failure_is_sanitized_503(service, monkeypatch):
    def fail(*args, **kwargs):
        raise RuntimeError("postgresql://secret-user:secret-password@db")
    monkeypatch.setattr(service.repository, "lexical", fail)
    fresh = SearchService(service.repository, service.settings)
    with TestClient(create_app(service.settings, fresh)) as client:
        response = client.get("/api/v1/jobs", params={"q": "notcached"})
        assert response.status_code == 503
        assert "secret" not in response.text
