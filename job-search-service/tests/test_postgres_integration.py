"""Uses only a disposable database on the explicitly configured test cluster."""
import os
from pathlib import Path
from uuid import uuid4

import psycopg
import pytest
from sqlalchemy import create_engine, text

from app.config import Settings
from app.adapters.outbound.catalog import CatalogError, CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository


@pytest.mark.skipif(os.environ.get("RUN_POSTGRES_TESTS") != "1", reason="Requires isolated PostgreSQL test cluster on 15432")
def test_real_postgres_read_only_schema_arrays_and_search(tmp_path):
    database = "search_python_test_" + uuid4().hex
    with psycopg.connect(host="127.0.0.1", port=15432, user="aresa_test", dbname="postgres", autocommit=True) as admin:
        admin.execute(f'CREATE DATABASE "{database}"')
    try:
        with psycopg.connect(host="127.0.0.1", port=15432, user="aresa_test", dbname=database, autocommit=True) as owner:
            sql = (Path(__file__).resolve().parents[1] / "docs/postgresql-schema.sql").read_text(encoding="utf-8")
            owner.execute(sql)
            for job_id, public in [("public", True), ("private", False)]:
                owner.execute("""INSERT INTO job_search_documents
                    (id,title,company,location,mode,skills,keywords,published)
                    VALUES (%s,%s,%s,%s,%s,%s,%s,%s)""",
                    (job_id, "Lập trình viên Java", "Demo", "Đà Nẵng", "Onsite", ["Java", "Spring Boot"], ["backend"], public))
        settings = Settings(_env_file=None, catalog_source="postgres", db_host="127.0.0.1", db_port=15432,
                            db_name=database, db_username="aresa_test", db_password="test-only-unused-trust",
                            index_path=tmp_path / "index", embedding_enabled=False)
        entries = list(CatalogRepository(settings).entries())
        assert len(entries) == 1
        assert entries[0].job.skills == ["Java", "Spring Boot"]
        repo = SearchRepository.build(settings, CatalogRepository(settings))
        assert repo.find_by_id("private") is None
        assert repo.lexical("java spring", "da nang", "Onsite", 5)[0]["id"] == "public"
        readonly = create_engine(settings.database_url, connect_args={"options": "-c default_transaction_read_only=on"})
        with readonly.connect() as connection:
            assert connection.execute(text("SHOW transaction_read_only")).scalar() == "on"
            with pytest.raises(Exception):
                connection.execute(text("DELETE FROM job_search_documents"))
        readonly.dispose()
        with psycopg.connect(host="127.0.0.1", port=15432, user="aresa_test", dbname=database, autocommit=True) as owner:
            assert owner.execute("SELECT count(*) FROM job_search_documents").fetchone()[0] == 2
            owner.execute("ALTER TABLE job_search_documents DROP COLUMN keywords")
        with pytest.raises(CatalogError):
            list(CatalogRepository(settings).entries())
    finally:
        with psycopg.connect(host="127.0.0.1", port=15432, user="aresa_test", dbname="postgres", autocommit=True) as admin:
            admin.execute(f'DROP DATABASE "{database}" WITH (FORCE)')
