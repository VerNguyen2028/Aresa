import pytest
from pydantic import ValidationError

from app.config import Settings


def test_dotenv_preserves_legacy_database_and_port_configuration(tmp_path):
    env = tmp_path / ".env"
    env.write_text("spring.profiles.active=postgres\nPORT=8085\nDB_HOST=localhost\nDB_PORT=5433\n"
                   "DB_NAME=aresa\nDB_USERNAME=search\nDB_PASSWORD=a@b:/#c\nDB_POOL_SIZE=3\n"
                   "SEARCH_RESULT_CACHE_BYTES=4194304\n", encoding="utf-8")
    settings = Settings(_env_file=env)
    assert settings.catalog_source == "postgres" and settings.port == 8085
    assert settings.database_url.password == "a@b:/#c"
    assert settings.database_url.port == 5433 and settings.db_pool_size == 3
    assert settings.search_result_cache_bytes == 4194304


def test_jdbc_url_compatibility_and_missing_credentials():
    settings = Settings(_env_file=None, catalog_source="postgres", db_url="jdbc:postgresql://user:pw@localhost:5432/aresa")
    assert settings.database_url.drivername == "postgresql+psycopg"
    assert settings.database_url.username == "user" and settings.database_url.password == "pw"
    separate = Settings(_env_file=None, catalog_source="postgres", db_url="jdbc:postgresql://localhost/aresa",
                        db_username="search", db_password="a@b:/#c")
    assert separate.database_url.username == "search" and separate.database_url.password == "a@b:/#c"
    with pytest.raises(ValidationError):
        Settings(_env_file=None, db_url="sqlite:///wrong.db")
    with pytest.raises(ValidationError):
        Settings(_env_file=None, catalog_source="postgres", db_username="", db_password="")


@pytest.mark.parametrize("field,value", [("hybrid_candidates", 0), ("rrf_k", 0), ("index_batch_size", 1),
                                        ("embedding_batch_size", 0), ("db_pool_size", 0)])
def test_resource_limits_are_validated(field, value):
    with pytest.raises(ValidationError):
        Settings(_env_file=None, **{field: value})
