"""Configuration settings for Aresa Candidate AI Service."""

from pathlib import Path
from urllib.parse import urlsplit

from pydantic import Field, field_validator, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict
from sqlalchemy.engine import make_url

ROOT = Path(__file__).resolve().parent.parent


class Settings(BaseSettings):
    """Runtime configuration loaded from environment variables and `.env`."""

    model_config = SettingsConfigDict(
        env_file=ROOT / ".env",
        extra="ignore",
        populate_by_name=True,
    )

    host: str = "0.0.0.0"
    port: int = Field(8089, ge=1, le=65535)
    cors_allowed_origins: str = (
        "https://aresa.tech,https://www.aresa.tech,"
        "http://localhost:3000,http://127.0.0.1:3000"
    )

    jwt_issuer_uri: str = "https://aresa.tech/iam"
    jwt_audience: str = "aresa-api"
    jwt_hmac_secret_base64: str = ""

    job_search_api_url: str = "http://127.0.0.1:8080"
    pro_api_url: str = "http://127.0.0.1:8081"
    rec_api_url: str = "http://127.0.0.1:8083"
    upstream_http_timeout: float = Field(10.0, ge=0.5, le=60.0)

    db_url: str = f"sqlite:///{(ROOT / 'data/ai_service.db').as_posix()}"

    llm_base_url: str = ""
    llm_api_key: str = ""
    llm_model: str = "gpt-4o-mini"
    llm_timeout_seconds: float = Field(30.0, ge=1.0, le=120.0)
    llm_temperature: float = Field(0.2, ge=0.0, le=1.5)

    harness_max_steps: int = Field(6, ge=1, le=15)
    harness_max_context_tokens: int = Field(6000, ge=500, le=128000)
    harness_compress_threshold_tokens: int = Field(4000, ge=300, le=128000)
    harness_recent_turns: int = Field(6, ge=1, le=50)
    harness_rag_top_k: int = Field(4, ge=1, le=20)
    harness_loop_timeout_seconds: float = Field(45.0, ge=2.0, le=300.0)

    sandbox_timeout_seconds: float = Field(5.0, ge=0.5, le=30.0)
    sandbox_max_memory_mb: int = Field(256, ge=64, le=2048)
    sandbox_max_output_bytes: int = Field(65536, ge=1024, le=1048576)
    max_cv_bytes: int = Field(5 * 1024 * 1024, ge=1024, le=20 * 1024 * 1024)
    max_prompt_chars: int = Field(8000, ge=100, le=32000)

    hitl_approval_ttl_seconds: int = Field(900, ge=30, le=86400)
    hitl_required_tools: str = "apply_to_job"

    @field_validator("llm_base_url")
    @classmethod
    def validate_llm_base_url(cls, value: str) -> str:
        cleaned = value.strip().rstrip("/")
        if not cleaned:
            return ""
        parsed = urlsplit(cleaned)
        if (
            parsed.scheme not in {"http", "https"}
            or not parsed.hostname
            or parsed.username is not None
            or parsed.password is not None
            or parsed.query
            or parsed.fragment
        ):
            raise ValueError("LLM_BASE_URL must be an HTTP(S) URL without credentials, query or fragment")
        return cleaned

    @model_validator(mode="after")
    def validate_upstream_urls(self) -> "Settings":
        for field_name in ("job_search_api_url", "pro_api_url", "rec_api_url"):
            value = getattr(self, field_name).strip().rstrip("/")
            parsed = urlsplit(value)
            if (
                parsed.scheme not in {"http", "https"}
                or not parsed.hostname
                or parsed.username is not None
                or parsed.password is not None
                or parsed.query
                or parsed.fragment
                or ".." in parsed.path.split("/")
            ):
                raise ValueError(
                    f"{field_name.upper()} must be an HTTP(S) base URL without credentials, query or fragment"
                )
            setattr(self, field_name, value)
        if self.harness_compress_threshold_tokens > self.harness_max_context_tokens:
            self.harness_compress_threshold_tokens = self.harness_max_context_tokens
        return self

    @property
    def sqlalchemy_database_url(self) -> str:
        raw = self.db_url.strip()
        if raw.startswith("jdbc:"):
            raw = raw.removeprefix("jdbc:")
        url = make_url(raw)
        backend = url.get_backend_name()
        if backend == "postgresql":
            return url.set(drivername="postgresql+psycopg").render_as_string(hide_password=False)
        if backend == "sqlite":
            return raw
        raise ValueError(f"Unsupported database backend: {backend}")

    @property
    def cors_origins_list(self) -> list[str]:
        return [origin.strip() for origin in self.cors_allowed_origins.split(",") if origin.strip()]

    @property
    def hitl_tool_set(self) -> set[str]:
        return {item.strip() for item in self.hitl_required_tools.split(",") if item.strip()}
