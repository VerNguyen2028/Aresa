import json
from types import SimpleNamespace

import pytest
from pydantic import ValidationError
from sqlalchemy.dialects import postgresql
from sqlalchemy.schema import CreateTable
from sqlalchemy import Integer, String

from app.adapters.outbound.entity import JobSearchDocument
from app.domain.model import CatalogEntry, Job
from app.adapters.outbound.catalog import CatalogError, CatalogRepository


def entry(**changes):
    value = {
        "job": {"id": "j1", "title": "Java Developer", "company": "Công ty A", "location": "Đà Nẵng",
                "salary": "", "mode": "Hybrid", "level": "Middle", "skills": ["Java"],
                "description": "Nội dung\nCV\tkiểm thử", "demo": True},
        "keywords": ["lập trình"], "published": True,
    }
    value.update(changes)
    return value


def repository(path):
    return CatalogRepository(SimpleNamespace(catalog_source="json", catalog_path=path))


def test_stream_preserves_duplicate_and_unpublished_entries(tmp_path):
    path = tmp_path / "jobs.json"
    path.write_text(json.dumps([entry(), entry(published=False)]), encoding="utf-8")
    stream = repository(path).entries()
    assert next(stream).job.id == "j1"
    assert next(stream).published is False
    with pytest.raises(StopIteration):
        next(stream)


@pytest.mark.parametrize("content", ["{}", "", "[", "[null]", "[] {}", "[{}]", "[1]", '[] true', '[{"published":"true"}]'])
def test_catalog_rejects_invalid_json_and_shape(tmp_path, content):
    path = tmp_path / "jobs.json"
    path.write_text(content, encoding="utf-8")
    with pytest.raises(CatalogError):
        list(repository(path).entries())


def test_missing_catalog_does_not_fall_back_to_demo(tmp_path):
    with pytest.raises(CatalogError):
        list(repository(tmp_path / "missing.json").entries())


@pytest.mark.parametrize("field,value", [
    ("id", "j 1"), ("id", ""), ("title", " "), ("title", "x" * 301),
    ("company", "\x01bad"), ("location", "bad\x85"), ("salary", None), ("demo", "true"),
    ("skills", [" "]), ("skills", ["x"] * 65), ("skills", [1]), ("description", "x" * 50_001),
])
def test_job_preserves_catalog_validation_limits(field, value):
    fields = entry()["job"]
    fields[field] = value
    with pytest.raises(ValidationError):
        Job.model_validate(fields)


def test_keyword_and_boolean_validation_is_strict():
    for changes in ({"published": "true"}, {"keywords": [" "]}, {"keywords": ["x"] * 65}, {"keywords": ["x" * 161]}):
        with pytest.raises(ValidationError):
            CatalogEntry.model_validate(entry(**changes))


def test_entity_matches_existing_postgres_read_model():
    ddl = str(CreateTable(JobSearchDocument.__table__).compile(dialect=postgresql.dialect()))
    assert "skills TEXT[] NOT NULL" in ddl
    assert "keywords TEXT[] NOT NULL" in ddl
    assert "PRIMARY KEY (id)" in ddl
    assert "title VARCHAR(300) NOT NULL" in ddl


def test_postgres_failure_does_not_load_demo(monkeypatch):
    from app.adapters.outbound import catalog

    def fail(*args, **kwargs):
        raise ValueError("private password must not leak")

    monkeypatch.setattr(catalog, "create_engine", fail)
    settings = SimpleNamespace(catalog_source="postgres", database_url="postgresql+psycopg://unused",
                               db_pool_size=5)
    with pytest.raises(CatalogError, match="no demo fallback") as failure:
        list(CatalogRepository(settings).entries())
    assert "private password" not in str(failure.value)


@pytest.mark.parametrize("mutation", ["missing", "nullable", "wrong_type", "short_text", "wrong_array"])
def test_schema_validation_rejects_incompatible_empty_database(monkeypatch, mutation):
    from app.adapters.outbound import catalog

    columns = [{"name": column.name, "type": column.type, "nullable": False}
               for column in JobSearchDocument.__table__.columns]
    if mutation == "missing":
        columns.pop()
    elif mutation == "nullable":
        columns[1]["nullable"] = True
    elif mutation == "wrong_type":
        columns[1]["type"] = Integer()
    elif mutation == "short_text":
        columns[1]["type"] = String(10)
    else:
        columns[7]["type"] = postgresql.ARRAY(Integer())
    monkeypatch.setattr(catalog, "inspect", lambda connection: SimpleNamespace(get_columns=lambda table: columns))
    with pytest.raises(CatalogError):
        CatalogRepository._validate_schema(object())
