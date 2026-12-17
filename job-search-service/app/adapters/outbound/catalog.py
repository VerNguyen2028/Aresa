"""Stream the validated JSON, PostgreSQL read model, or public REC/ORG APIs."""

from collections.abc import Iterator
from functools import lru_cache
import json
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener
from uuid import UUID

import ijson
from pydantic import ValidationError
from sqlalchemy import create_engine, inspect, select
from sqlalchemy.exc import SQLAlchemyError

from app.adapters.outbound.entity import JobSearchDocument
from app.config import ROOT
from app.domain.model import CatalogEntry, _text

_API_RESPONSE_LIMIT = 32 * 1024 * 1024


class CatalogError(RuntimeError):
    pass


class _NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, response, code, message, headers, target):
        return None


def _uuid(value):
    if not isinstance(value, str) or len(value) != 36:
        raise ValueError("Expected a canonical UUID")
    return str(UUID(value))


class CatalogRepository:
    def __init__(self, settings):
        self.settings = settings

    def entries(self) -> Iterator[CatalogEntry]:
        if self.settings.catalog_source == "postgres":
            yield from self._postgres()
        elif self.settings.catalog_source == "rec-api":
            yield from self._rec_api()
        else:
            yield from self._json()

    def _api_json(self, url):
        try:
            # Redirects must not move a configured backend request to another host.
            opener = build_opener(_NoRedirect())
            with opener.open(Request(url, headers={"Accept": "application/json"}),
                             timeout=self.settings.catalog_http_timeout) as response:
                if response.status != 200 or response.headers.get_content_type() != "application/json":
                    raise ValueError("Expected a JSON response")
                body = response.read(_API_RESPONSE_LIMIT + 1)
                if len(body) > _API_RESPONSE_LIMIT:
                    raise ValueError("API catalog response exceeds 32 MiB")
                return json.loads(body)
        except (HTTPError, URLError, TimeoutError, OSError, ValueError) as error:
            raise CatalogError("Cannot read the REC/ORG API catalog; no demo fallback was used") from error

    def _rec_api(self) -> Iterator[CatalogEntry]:
        size = 50
        initial_total = None
        seen = set()

        @lru_cache(maxsize=1024)
        def company(company_id):
            value = self._api_json(f"{self.settings.org_api_url}/api/v1/companies/{company_id}")
            if (not isinstance(value, dict) or _uuid(value["companyId"]) != company_id
                    or type(value["verified"]) is not bool or type(value["canRecruit"]) is not bool):
                raise ValueError("Invalid ORG company response")
            return value

        try:
            for page in range(100_001):
                payload = self._api_json(f"{self.settings.rec_api_url}/api/v1/jobs?page={page}&size={size}")
                if not isinstance(payload, dict) or not isinstance(payload["items"], list):
                    raise ValueError("Invalid REC page")
                total, pages = payload["total"], payload["totalPages"]
                if (any(type(payload[key]) is not int for key in ("page", "size", "total", "totalPages"))
                        or payload["page"] != page or payload["size"] != size
                        or total < 0 or not 0 <= pages <= 100_001 or pages != (total + size - 1) // size
                        or len(payload["items"]) != min(size, max(total - page * size, 0))):
                    raise ValueError("Invalid REC pagination")
                if initial_total is None:
                    initial_total = total
                elif initial_total != total:
                    raise ValueError("REC catalog changed during indexing; retry the build")
                for value in payload["items"]:
                    if not isinstance(value, dict):
                        raise ValueError("Invalid REC job")
                    job_id = _uuid(value["jobId"])
                    if job_id in seen:
                        raise ValueError("REC catalog repeated a job; retry the build")
                    seen.add(job_id)
                    if value["status"] in {"DRAFT", "PAUSED", "CLOSED"}:
                        continue
                    if value["status"] != "PUBLISHED":
                        raise ValueError("Unknown REC job status")
                    company_id = _uuid(value["companyId"])
                    organization = company(company_id)
                    if not organization["verified"] or not organization["canRecruit"]:
                        continue
                    work_mode = value["workMode"] if value["workMode"] is not None else ""
                    if not isinstance(work_mode, str):
                        raise ValueError("Invalid REC workMode")
                    _text(work_mode, 80, required=False)
                    # REC accepts free text; only known modes enter the search facet, with the original kept in REC.
                    mode = {"hybrid": "Hybrid", "onsite": "Onsite", "remote": "Remote"}.get(
                        work_mode.strip().casefold(), "")
                    texts = ["" if value.get(key) is None else value[key] for key in ("requirements", "description")]
                    if any(not isinstance(text, str) or len(text.encode("utf-16-le")) // 2 > 50_000 for text in texts):
                        raise ValueError("Invalid REC description or requirements")
                    # shortcut: retrieval text is capped at 50000 UTF-16 units; extend the search DTO before indexing longer text.
                    description = "\n\n".join(text for text in texts if text).encode("utf-16-le")[:100_000].decode("utf-16-le", errors="ignore")
                    yield CatalogEntry.model_validate({
                        "job": {"id": job_id, "title": value["title"], "company": organization["name"],
                                "companyLogoFileId": _uuid(organization["logoFileId"]) if organization.get("logoFileId") else None,
                                "publishedAt": value.get("publishedAt"),
                                "applicationDeadline": value.get("applicationDeadline"),
                                "location": value["location"] if value["location"] is not None else "",
                                "salary": "", "mode": mode, "level": "",
                                "skills": value["skills"], "description": description, "demo": False},
                        "keywords": [], "published": True,
                    })
                if page + 1 >= pages:
                    return
            raise ValueError("REC pagination exceeds the supported range")
        except (KeyError, TypeError, ValueError, ValidationError) as error:
            raise CatalogError("Cannot read a valid REC/ORG API catalog; no demo fallback was used") from error

    def _json(self) -> Iterator[CatalogEntry]:
        path = self.settings.catalog_path or ROOT / "data" / "jobs.json"
        try:
            with Path(path).open("rb") as stream:
                first = stream.read(1)
                while first in (b" ", b"\t", b"\r", b"\n"):
                    first = stream.read(1)
                if first != b"[":
                    raise CatalogError("Job catalog must be a JSON array")
                stream.seek(0)
                # Exhausting the parser also rejects trailing content and incomplete arrays.
                for entry in ijson.items(stream, "item", multiple_values=False):
                    yield CatalogEntry.model_validate(entry)
        except (OSError, ijson.JSONError, ValidationError) as error:
            raise CatalogError("Cannot read a valid JSON job catalog") from error

    def _postgres(self) -> Iterator[CatalogEntry]:
        engine = None
        try:
            engine = create_engine(
                self.settings.database_url,
                pool_size=self.settings.db_pool_size,
                max_overflow=0,
                pool_timeout=10,
                pool_pre_ping=True,
                isolation_level="REPEATABLE READ",
                connect_args={"connect_timeout": 10, "options": "-c default_transaction_read_only=on"},
            )
            with engine.connect() as connection, connection.begin():
                self._validate_schema(connection)
                statement = select(JobSearchDocument.__table__).where(JobSearchDocument.published.is_(True))
                with connection.execution_options(yield_per=1000).execute(statement) as result:
                    for row in result.mappings():
                        values = dict(row)
                        keywords = values.pop("keywords")
                        published = values.pop("published")
                        yield CatalogEntry.model_validate({"job": values, "keywords": keywords, "published": published})
        except (SQLAlchemyError, ValidationError, ValueError) as error:
            # Credentials and connection strings must not appear in HTTP/log messages.
            raise CatalogError("Cannot read a valid PostgreSQL job catalog; no demo fallback was used") from error
        finally:
            if engine is not None:
                engine.dispose()

    @staticmethod
    def _validate_schema(connection) -> None:
        columns = {column["name"]: column for column in inspect(connection).get_columns("job_search_documents")}
        for expected in JobSearchDocument.__table__.columns:
            actual = columns.get(expected.name)
            if actual is None or actual["type"]._type_affinity is not expected.type._type_affinity:
                raise CatalogError(f"Invalid read-model column: {expected.name}")
            if actual["nullable"]:
                raise CatalogError(f"Read-model column must be NOT NULL: {expected.name}")
            if getattr(expected.type, "length", None) is not None:
                length = getattr(actual["type"], "length", None)
                if length is not None and length < expected.type.length:
                    raise CatalogError(f"Read-model column is too short: {expected.name}")
            if hasattr(expected.type, "item_type"):
                if actual["type"].item_type._type_affinity is not expected.type.item_type._type_affinity:
                    raise CatalogError(f"Invalid read-model array: {expected.name}")
