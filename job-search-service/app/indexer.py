"""Build a new snapshot; publish it only after source validation and indexing succeed."""
import argparse
import hashlib
import logging
from tempfile import TemporaryFile
from types import SimpleNamespace

from app.config import Settings
from app.adapters.outbound.catalog import CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository
from app.domain.model import CatalogEntry


def open_index(settings: Settings, *, rebuild: bool = False):
    embedding = None
    if settings.embedding_enabled:
        from app.adapters.outbound.embedding import EmbeddingService
        embedding = EmbeddingService(settings)
    if rebuild or not (settings.index_path / "manifest.json").exists():
        return SearchRepository.build(settings, CatalogRepository(settings), embedding)
    return SearchRepository(settings, embedding)


def refresh_rec_index(settings: Settings, current: SearchRepository):
    """Capture one validated catalog and rebuild only when indexed content changes."""
    digest = hashlib.sha256()
    with TemporaryFile() as snapshot:
        for entry in CatalogRepository(settings).entries():
            line = entry.model_dump_json().encode("utf-8") + b"\n"
            digest.update(line)
            snapshot.write(line)

        if digest.hexdigest() == current.catalog_digest:
            return current

        def entries():
            snapshot.seek(0)
            yield from (CatalogEntry.model_validate_json(line) for line in snapshot)

        return SearchRepository.build(settings, SimpleNamespace(entries=entries), current.embedding)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.parse_args()
    logging.basicConfig(level=logging.INFO)
    index = open_index(Settings(), rebuild=True)
    print(f"Built snapshot {index.generation}: {index.table.count_rows()} published jobs")
