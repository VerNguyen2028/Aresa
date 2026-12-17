"""Validated catalog records shared by all data sources."""

from datetime import datetime, timezone
from typing import Annotated

from pydantic import BaseModel, ConfigDict, Field, field_validator


def _text(value: str, limit: int, required: bool = True) -> str:
    if required and not value.strip():
        raise ValueError("Text must not be blank")
    if len(value.encode("utf-16-le")) // 2 > limit:
        raise ValueError(f"Text exceeds {limit} characters")
    if any((ord(c) < 32 or 127 <= ord(c) <= 159) and c not in "\n\r\t" for c in value):
        raise ValueError("Control characters are not allowed")
    return value


class Job(BaseModel):
    model_config = ConfigDict(strict=True, extra="forbid", frozen=True)

    id: str = Field(max_length=128)
    title: str = Field(max_length=300)
    company: str = Field(max_length=200)
    companyLogoFileId: str | None = Field(default=None, max_length=36)
    publishedAt: str | None = Field(default=None, max_length=40)
    applicationDeadline: str | None = Field(default=None, max_length=40)
    location: str = Field(max_length=200)
    salary: str = Field(max_length=200)
    mode: str = Field(max_length=32)
    level: str = Field(max_length=80)
    skills: list[Annotated[str, Field(max_length=120)]] = Field(max_length=64)
    description: str = Field(max_length=50_000)
    demo: bool

    @field_validator("id", "title", "company", "location", "salary", "mode", "level", "description")
    @classmethod
    def validate_text(cls, value: str, info) -> str:
        limits = {"id": 128, "title": 300, "company": 200, "location": 200,
                  "salary": 200, "mode": 32, "level": 80, "description": 50_000}
        _text(value, limits[info.field_name], info.field_name in {"id", "title", "company"})
        if info.field_name == "id" and any(c.isspace() for c in value):
            raise ValueError("Job id cannot contain whitespace")
        return value

    @field_validator("publishedAt", "applicationDeadline")
    @classmethod
    def validate_timestamp(cls, value: str | None) -> str | None:
        if value is None:
            return None
        time = datetime.fromisoformat(value)
        if time.tzinfo is None:
            raise ValueError("Job timestamps must include a timezone")
        return time.astimezone(timezone.utc).isoformat(timespec="microseconds")

    @field_validator("skills")
    @classmethod
    def validate_skills(cls, values: list[str]) -> list[str]:
        for value in values:
            _text(value, 120)
        return values


class CatalogEntry(BaseModel):
    model_config = ConfigDict(strict=True, extra="forbid", frozen=True)

    job: Job
    keywords: list[Annotated[str, Field(max_length=160)]] = Field(max_length=64)
    published: bool

    @field_validator("keywords")
    @classmethod
    def validate_keywords(cls, values: list[str]) -> list[str]:
        for value in values:
            _text(value, 160)
        return values
