from pathlib import Path
from typing import Literal
from urllib.parse import urlsplit

from pydantic import AliasChoices, Field, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict
from sqlalchemy import URL
from sqlalchemy.engine import make_url

ROOT = Path(__file__).resolve().parent.parent


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=ROOT / ".env", extra="ignore", populate_by_name=True)

    port: int = Field(8080, ge=1, le=65535)
    catalog_source: Literal["json", "postgres", "rec-api"] = "json"
    catalog_path: Path = Field(ROOT / "data/jobs.json", validation_alias=AliasChoices("JOB_CATALOG_PATH", "catalog_path"))
    index_path: Path = Field(ROOT / "data/python-search-index", validation_alias=AliasChoices("SEARCH_INDEX_PATH", "index_path"))
    cors_allowed_origins: str = "http://localhost:3000,http://127.0.0.1:3000,http://localhost:8081,http://127.0.0.1:8081"
    db_url: str = ""
    db_host: str = "localhost"
    db_port: int = Field(5432, ge=1, le=65535)
    db_name: str = "aresa"
    db_username: str = ""
    db_password: str = ""
    db_pool_size: int = Field(5, ge=1, le=32)
    rec_api_url: str = "http://127.0.0.1:8083"
    org_api_url: str = "http://127.0.0.1:8082"
    catalog_http_timeout: float = Field(10, ge=0.1, le=60)
    rec_refresh_interval_seconds: int = Field(20, ge=1, le=3600)
    legacy_profile: str = Field("", validation_alias=AliasChoices("SPRING_PROFILES_ACTIVE", "spring.profiles.active"), exclude=True)
    embedding_enabled: bool = True
    embedding_model: str = "intfloat/multilingual-e5-small"
    embedding_revision: str | None = "614241f622f53c4eeff9890bdc4f31cfecc418b3"
    embedding_cache_path: Path = ROOT / "data/models"
    embedding_device: str = "cpu"
    embedding_batch_size: int = Field(16, ge=1, le=128)
    embedding_threads: int = Field(2, ge=1, le=32)
    index_batch_size: int = Field(512, ge=16, le=4096)
    hybrid_candidates: int = Field(200, ge=10, le=1000)
    rrf_k: int = Field(60, ge=1, le=1000)
    search_result_cache_bytes: int = Field(16777216, ge=1024)
    search_suggestion_cache_bytes: int = Field(4194304, ge=1024)

    @model_validator(mode="after")
    def validate_source(self):
        if self.legacy_profile:
            if self.legacy_profile != "postgres":
                raise ValueError("Only the legacy postgres profile is supported; use CATALOG_SOURCE")
            self.catalog_source = "postgres"
        if self.catalog_source == "postgres" and not self.db_url and not (self.db_username and self.db_password):
            raise ValueError("PostgreSQL requires DB_USERNAME and DB_PASSWORD or DB_URL")
        if self.db_url and make_url(self.db_url.removeprefix("jdbc:")).get_backend_name() != "postgresql":
            raise ValueError("DB_URL must use PostgreSQL")
        if self.catalog_source == "rec-api":
            for field in ("rec_api_url", "org_api_url"):
                value = getattr(self, field).rstrip("/")
                parsed = urlsplit(value)
                if (parsed.scheme not in {"http", "https"} or not parsed.hostname
                        or parsed.username is not None or parsed.password is not None
                        or parsed.query or parsed.fragment or ".." in parsed.path.split("/")):
                    raise ValueError("REC_API_URL and ORG_API_URL must be HTTP(S) base URLs without credentials, query or fragment")
                parsed.port
                setattr(self, field, value)
        return self

    @property
    def database_url(self):
        if self.db_url:
            url = make_url(self.db_url.removeprefix("jdbc:"))
            return url.set(drivername="postgresql+psycopg", username=url.username or self.db_username or None,
                           password=url.password or self.db_password or None)
        return URL.create("postgresql+psycopg", username=self.db_username, password=self.db_password,
                          host=self.db_host, port=self.db_port, database=self.db_name)

    @property
    def source_identity(self) -> str:
        if self.catalog_source == "json":
            return f"json:{self.catalog_path.resolve()}"
        if self.catalog_source == "rec-api":
            return f"rec-api:{self.rec_api_url}|org:{self.org_api_url}"
        url = make_url(self.database_url)
        return f"postgres:{url.host}:{url.port}/{url.database}"
