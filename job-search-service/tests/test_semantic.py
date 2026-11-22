"""Opt-in relevance smoke test using the downloaded model, never random vectors."""
import os
from types import SimpleNamespace

import pytest

from app.config import Settings
from app.domain.model import CatalogEntry
from app.adapters.outbound.catalog import CatalogRepository
from app.adapters.outbound.lance_index import SearchRepository
from app.application.search import SearchService
from app.adapters.outbound.embedding import EmbeddingService


@pytest.mark.semantic
@pytest.mark.skipif(os.environ.get("RUN_SEMANTIC_TESTS") != "1", reason="Set RUN_SEMANTIC_TESTS=1 for real local model")
def test_real_multilingual_retrieval_across_industries(tmp_path):
    settings = Settings(_env_file=None, index_path=tmp_path / "semantic")
    embedding = EmbeddingService(settings)
    documents = [
        ("software", "Software Engineer", "Object oriented programming. Design classes, inheritance, polymorphism and encapsulation using Java."),
        ("accounting", "Financial Accountant", "Prepare financial statements, reconcile bank accounts, manage bookkeeping and corporate tax returns."),
        ("nursing", "Registered Nurse", "Provide clinical patient care, monitor vital signs, administer prescribed medicines and support patients in hospital."),
        ("mechanic", "Automotive Technician", "Repair car engines, diagnose vehicle faults, replace worn brakes and service automotive transmissions."),
        ("cooking", "Restaurant Chef", "Prepare fresh meals, cook restaurant dishes, plan menus and maintain food hygiene in the kitchen."),
    ]
    records = [CatalogEntry.model_validate({"job": {"id": job_id, "title": title, "company": "Demo",
        "location": "Đà Nẵng", "salary": "", "mode": "Onsite", "level": "", "skills": [],
        "description": description, "demo": True}, "keywords": [], "published": True})
        for job_id, title, description in documents]
    repo = SearchRepository.build(settings, SimpleNamespace(entries=lambda: iter(records)), embedding)
    service = SearchService(repo, settings)
    for query, expected in [("lập trình hướng đối tượng", "software"),
                            ("làm sổ sách kế toán và kê khai thuế", "accounting"),
                            ("chăm sóc bệnh nhân tại bệnh viện", "nursing"),
                            ("sửa chữa động cơ ô tô", "mechanic"),
                            ("nấu ăn trong nhà hàng", "cooking")]:
        assert not repo.lexical(query, "", "", 5)
        result = service.search(query)
        assert result.items[0].id == expected, (query, [job.id for job in result.items])
        assert result.searchMode == "hybrid"
    assert repo.semantic("OOP", "", "", 5)[0]["id"] == "software"
    assert not service.search("chăm sóc bệnh nhân", location="Hà Nội").items
    demo_settings = settings.model_copy(update={"index_path": tmp_path / "demo"})
    demo = SearchRepository.build(demo_settings, CatalogRepository(demo_settings), embedding)
    oop = SearchService(demo, demo_settings).search("OOP", size=3)
    assert oop.items[0].id in {"j4", "j-demo-java", "j-demo-cpp", "j-demo-dotnet"}
