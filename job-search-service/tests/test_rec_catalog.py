import copy
import io
import json
from time import monotonic, sleep
from email.message import Message
from urllib.error import HTTPError, URLError
from uuid import UUID

import pytest
from fastapi.testclient import TestClient
from pydantic import ValidationError

from app.config import Settings
from app.adapters.outbound import catalog
from app.adapters.outbound.catalog import CatalogError, CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository
from app.domain.text import document_text
from app.main import create_app

COMPANY = "2a6de253-d3ec-4e1e-9b61-e53e272aa400"
REC = "http://127.0.0.1:8083"
ORG = "http://127.0.0.1:8082"


def job(number=1, **changes):
    value = {"jobId": str(UUID(int=number)), "companyId": COMPANY, "title": "Java Developer",
             "description": "Phát triển API.", "requirements": "Có kinh nghiệm Spring Boot.",
             "location": "Đà Nẵng", "workMode": "Hybrid", "skills": ["Java", "Spring Boot"],
             "status": "PUBLISHED"}
    return {**value, **changes}


def company(**changes):
    return {"companyId": COMPANY, "name": "Công ty Aresa", "verified": True,
            "canRecruit": True, **changes}


def page(items, number=0, total=None):
    total = len(items) if total is None else total
    return {"items": items, "page": number, "size": 50, "total": total,
            "totalPages": (total + 49) // 50}


def repository(monkeypatch, pages, organization=None):
    repo = CatalogRepository(Settings(_env_file=None, catalog_source="rec-api"))
    calls = []

    def read(url):
        calls.append(url)
        if url == f"{ORG}/api/v1/companies/{COMPANY}":
            return copy.deepcopy(company() if organization is None else organization)
        for number, payload in enumerate(pages):
            if url == f"{REC}/api/v1/jobs?page={number}&size=50":
                return copy.deepcopy(payload)
        raise AssertionError(f"Unexpected URL: {url}")

    monkeypatch.setattr(repo, "_api_json", read)
    return repo, calls


def test_service_refreshes_changed_rec_and_org_catalog_without_restart(monkeypatch, tmp_path):
    settings = Settings(_env_file=None, catalog_source="rec-api", index_path=tmp_path / "index",
                        embedding_enabled=False, rec_refresh_interval_seconds=1)
    first, second = job(1), job(2, title="AI Engineer")
    data = {"jobs": [first], "verified": True, "fail": False}

    def read(self, url):
        if data["fail"]:
            raise CatalogError("fixture unavailable")
        if url == f"{ORG}/api/v1/companies/{COMPANY}":
            return company(verified=data["verified"], canRecruit=data["verified"])
        assert url == f"{REC}/api/v1/jobs?page=0&size=50"
        return page(copy.deepcopy(data["jobs"]))

    monkeypatch.setattr(CatalogRepository, "_api_json", read)
    second_path = f"/api/v1/jobs/{second['jobId']}"

    def wait_for(client, path, predicate):
        end = monotonic() + 12
        while monotonic() < end:
            response = client.get(path)
            if predicate(response):
                return
            sleep(0.08)
        pytest.fail(f"Search did not refresh {path}: {response.status_code}")

    with TestClient(create_app(settings)) as client:
        assert client.get(second_path).status_code == 404
        data["jobs"] = [first, second]
        wait_for(client, second_path, lambda response: response.status_code == 200)
        manifest = settings.index_path / "manifest.json"
        generation = json.loads(manifest.read_text(encoding="utf-8"))["table"]
        sleep(1.3)
        assert json.loads(manifest.read_text(encoding="utf-8"))["table"] == generation

        data["jobs"] = [first, {**second, "title": "Senior AI Engineer"}]
        wait_for(client, second_path, lambda response: response.status_code == 200
                 and response.json()["title"] == "Senior AI Engineer")
        data["fail"] = True
        data["jobs"] = []
        sleep(1.3)
        assert client.get(second_path).status_code == 200

        data["fail"] = False
        data["jobs"] = [first, {**second, "status": "CLOSED"}]
        wait_for(client, second_path, lambda response: response.status_code == 404)
        data["verified"] = False
        wait_for(client, f"/api/v1/jobs/{first['jobId']}", lambda response: response.status_code == 404)


def test_rec_browse_uses_publish_date_while_named_search_finds_ai(monkeypatch, tmp_path):
    from app.application.search import SearchService

    ai = job(1, title="AI Engineer", publishedAt="2026-10-02T10:00:00Z")
    ml = job(2, title="Machine Learning Engineer", publishedAt="2026-10-03T10:00:00Z")
    repo, _ = repository(monkeypatch, [page([ai, ml])])
    settings = Settings(_env_file=None, catalog_source="rec-api", index_path=tmp_path / "index",
                        embedding_enabled=False)
    index = SearchRepository.build(settings, repo)
    service = SearchService(index, settings)
    first = service.search(size=1)
    assert [value.id for value in first.items] == [ml["jobId"]]
    assert [value.id for value in service.search(size=1, cursor=first.nextCursor).items] == [ai["jobId"]]
    assert service.search(q="AI Engineer").items[0].id == ai["jobId"]


def test_rec_ids_publication_mapping_pagination_and_org_lookup(monkeypatch):
    jobs = [job(number) for number in range(1, 52)]
    jobs[0]["workMode"] = "hYbRiD"
    repo, calls = repository(monkeypatch, [page(jobs[:50], total=51), page(jobs[50:], 1, 51)])
    entries = list(repo.entries())
    assert len(entries) == 51
    assert entries[0].job.id == jobs[0]["jobId"]
    assert entries[-1].job.id == jobs[-1]["jobId"]
    assert entries[0].job.company == "Công ty Aresa"
    assert entries[0].job.mode == "Hybrid"
    assert entries[0].job.skills == ["Java", "Spring Boot"]
    assert entries[0].job.salary == entries[0].job.level == ""
    assert entries[0].job.description == "Có kinh nghiệm Spring Boot.\n\nPhát triển API."
    assert entries[0].job.demo is False and entries[0].published is True
    assert calls.count(f"{ORG}/api/v1/companies/{COMPANY}") == 1
    assert len([url for url in calls if "/jobs?" in url]) == 2


def test_draft_closed_and_unverified_companies_do_not_enter_catalog(monkeypatch):
    repo, _ = repository(monkeypatch, [page([job(1), job(2, status="DRAFT"), job(3, status="CLOSED"), job(4, status="PAUSED")])])
    assert [entry.job.id for entry in repo.entries()] == [job(1)["jobId"]]
    repo, _ = repository(monkeypatch, [page([job()])], company(verified=False, canRecruit=False))
    assert list(repo.entries()) == []


def test_empty_rec_catalog_is_empty_not_demo(monkeypatch):
    repo, calls = repository(monkeypatch, [page([])])
    assert list(repo.entries()) == []
    assert len(calls) == 1


@pytest.mark.parametrize("changes", [
    {"jobId": "j1"}, {"companyId": "lumi"}, {"title": ""}, {"location": 42},
    {"workMode": "x" * 81}, {"workMode": "bad\x01"}, {"workMode": 42}, {"skills": [1]},
    {"requirements": False}, {"description": "x" * 50_001}, {"status": "UNKNOWN"},
])
def test_invalid_rec_record_fails_closed(monkeypatch, changes):
    repo, _ = repository(monkeypatch, [page([job(**changes)])])
    with pytest.raises(CatalogError, match="no demo fallback"):
        list(repo.entries())


@pytest.mark.parametrize("location,work_mode,expected_mode", [
    (None, None, ""), ("", "", ""), ("", "  rEmOtE  ", "Remote"),
    ("Hà Nội", "Tại văn phòng", ""), ("Đà Nẵng", "Freelance", ""),
])
def test_optional_rec_location_and_mode_do_not_abort_catalog(monkeypatch, location, work_mode, expected_mode):
    repo, _ = repository(monkeypatch, [page([job(location=location, workMode=work_mode)])])
    entry = next(repo.entries())
    assert entry.job.location == (location if location is not None else "")
    assert entry.job.mode == expected_mode
    assert "Java Developer" in document_text(entry)


def test_rec_job_without_location_or_mode_can_be_indexed_searched_and_filtered(monkeypatch, tmp_path):
    repo, _ = repository(monkeypatch, [page([job(location=None, workMode=None)])])
    settings = Settings(_env_file=None, catalog_source="rec-api", index_path=tmp_path / "index", embedding_enabled=False)
    index = SearchRepository.build(settings, repo)
    stored = index.find_by_id(job()["jobId"])
    assert stored.location == stored.mode == ""
    assert [row["id"] for row in index.lexical("Java", "", "", 10)] == [stored.id]
    assert [value.id for value in index.browse("", "", 0, 10)[0]] == [stored.id]
    assert index.browse("Hà Nội", "", 0, 10)[0] == []
    assert index.browse("", "Remote", 0, 10)[0] == []


@pytest.mark.parametrize("changes", [{"companyId": str(UUID(int=99))}, {"name": ""},
                                          {"verified": "true"}, {"canRecruit": 1}])
def test_invalid_org_record_fails_closed(monkeypatch, changes):
    repo, _ = repository(monkeypatch, [page([job()])], company(**changes))
    with pytest.raises(CatalogError):
        list(repo.entries())


@pytest.mark.parametrize("changes", [{"page": 1}, {"size": 10}, {"totalPages": 2},
                                          {"total": True}, {"items": []}])
def test_invalid_page_fails_closed(monkeypatch, changes):
    repo, _ = repository(monkeypatch, [{**page([job()]), **changes}])
    with pytest.raises(CatalogError):
        list(repo.entries())


def test_changed_or_repeated_paginated_data_requires_rebuild_retry(monkeypatch):
    first = [job(number) for number in range(1, 51)]
    for second in [page([job(1)], 1, 51), page([job(51), job(52)], 1, 52)]:
        repo, _ = repository(monkeypatch, [page(first, total=51), second])
        with pytest.raises(CatalogError):
            list(repo.entries())


def test_retrieval_description_is_bounded_without_inventing_rec_fields(monkeypatch):
    repo, _ = repository(monkeypatch, [page([job(requirements="Y" * 49_999, description="😀" * 25_000)])])
    text = next(repo.entries()).job.description
    assert len(text.encode("utf-16-le")) // 2 == 50_000
    assert text.startswith("Y" * 49_999)


@pytest.mark.parametrize("field,value", [("rec_api_url", "file:///etc/passwd"),
    ("org_api_url", "https://user:secret@example.com"),
    ("rec_api_url", "https://example.com?token=secret"),
    ("org_api_url", "https://example.com/#fragment"),
    ("rec_api_url", "http://127.0.0.1:99999"), ("catalog_http_timeout", 0),
    ("catalog_http_timeout", 61)])
def test_api_configuration_rejects_unsafe_urls_and_unbounded_timeout(field, value):
    with pytest.raises(ValidationError):
        Settings(_env_file=None, catalog_source="rec-api", **{field: value})


def test_source_fingerprint_binds_both_backends_and_normalizes_trailing_slash():
    first = Settings(_env_file=None, catalog_source="rec-api", rec_api_url=REC + "/")
    assert first.source_identity == f"rec-api:{REC}|org:{ORG}"
    changed = Settings(_env_file=None, catalog_source="rec-api", org_api_url="https://org.example.com")
    assert first.source_identity != changed.source_identity


@pytest.mark.parametrize("failure", [URLError("private-password"), TimeoutError("private-password"),
    HTTPError(REC, 302, "private-password", {}, None)])
def test_network_and_redirect_failures_are_sanitized(monkeypatch, failure):
    class Opener:
        def open(self, request, timeout):
            assert request.full_url == REC + "/api/v1/jobs"
            assert timeout == 10
            raise failure

    def opener(handler):
        assert isinstance(handler, catalog._NoRedirect)
        return Opener()

    monkeypatch.setattr(catalog, "build_opener", opener)
    repo = CatalogRepository(Settings(_env_file=None, catalog_source="rec-api"))
    with pytest.raises(CatalogError, match="no demo fallback") as result:
        repo._api_json(REC + "/api/v1/jobs")
    assert "private-password" not in str(result.value)


def test_http_reader_limits_response_and_accepts_only_json(monkeypatch):
    monkeypatch.setattr(catalog, "_API_RESPONSE_LIMIT", 64)

    class Response(io.BytesIO):
        status = 200
        headers = Message()

    class Opener:
        body = json.dumps({"items": []}).encode()

        def open(self, request, timeout):
            return Response(self.body)

    response = Opener()
    monkeypatch.setattr(catalog, "build_opener", lambda handler: response)
    repo = CatalogRepository(Settings(_env_file=None, catalog_source="rec-api"))
    Response.headers["Content-Type"] = "application/json"
    assert repo._api_json(REC) == {"items": []}
    response.body = b"x" * 65
    with pytest.raises(CatalogError):
        repo._api_json(REC)
    response.body = b"{}"
    Response.headers.replace_header("Content-Type", "text/html")
    with pytest.raises(CatalogError):
        repo._api_json(REC)
