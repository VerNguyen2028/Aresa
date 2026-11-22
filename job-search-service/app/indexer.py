"""Build a new snapshot; publish it only after source validation and indexing succeed."""
import argparse
import logging

from app.config import Settings
from app.adapters.outbound.catalog import CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository
from app.adapters.outbound.embedding import EmbeddingService


def open_index(settings: Settings, *, rebuild: bool = False):
    embedding = EmbeddingService(settings) if settings.embedding_enabled else None
    if rebuild or not (settings.index_path / "manifest.json").exists():
        return SearchRepository.build(settings, CatalogRepository(settings), embedding)
    return SearchRepository(settings, embedding)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.parse_args()
    logging.basicConfig(level=logging.INFO)
    index = open_index(Settings(), rebuild=True)
    print(f"Built snapshot {index.generation}: {index.table.count_rows()} published jobs")
