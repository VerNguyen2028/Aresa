from concurrent.futures import ThreadPoolExecutor
from types import SimpleNamespace
from unittest.mock import Mock

import numpy as np
import pytest

from app.adapters.outbound.embedding import EmbeddingService
from app.domain.text import document_text


@pytest.fixture
def settings(tmp_path):
    return SimpleNamespace(
        embedding_model="intfloat/multilingual-e5-small",
        embedding_revision="pinned-commit",
        embedding_cache_path=tmp_path / "models",
        embedding_device="cpu",
        embedding_batch_size=16,
        embedding_threads=2,
    )


@pytest.fixture
def model(monkeypatch):
    instance = Mock()
    instance.get_embedding_dimension.return_value = 3
    instance._first_module.return_value = SimpleNamespace(
        auto_model=SimpleNamespace(config=SimpleNamespace(_commit_hash="resolved-commit"))
    )
    instance.encode.side_effect = lambda texts, **kwargs: np.array([[3., 4., 0.]] * len(texts))
    factory = Mock(return_value=instance)
    monkeypatch.setattr("app.adapters.outbound.embedding.SentenceTransformer", factory)
    return instance, factory


def test_real_model_configuration_and_asymmetric_prefixes_preserve_vietnamese(settings, model):
    instance, factory = model
    service = EmbeddingService(settings)
    factory.assert_called_once_with(
        settings.embedding_model, revision="pinned-commit", cache_folder=str(settings.embedding_cache_path),
        device="cpu", trust_remote_code=False,
    )
    assert instance.max_seq_length == 512
    assert service.dimensions == 3
    assert service.query("Điều dưỡng") == pytest.approx([0.6, 0.8, 0.0])
    assert service.documents(["Kế toán", "Thiết kế giao diện"]) == [[0.6, 0.8, 0.0], [0.6, 0.8, 0.0]]
    assert instance.encode.call_args_list[0].args[0] == ["query: Điều dưỡng"]
    assert instance.encode.call_args_list[1].args[0] == ["passage: Kế toán", "passage: Thiết kế giao diện"]
    assert instance.encode.call_args.kwargs["normalize_embeddings"] is True


def test_query_cache_is_bounded_thread_safe_and_does_not_expose_cached_vectors(settings, model):
    instance, _ = model
    service = EmbeddingService(settings)
    with ThreadPoolExecutor(max_workers=6) as executor:
        vectors = list(executor.map(service.query, ["OOP"] * 30))
    assert instance.encode.call_count == 1
    vectors[0][0] = 100
    assert service.query("OOP")[0] == pytest.approx(0.6)
    for i in range(256):
        service.query(f"job {i}")
    assert len(service._queries) == 256
    service.query("OOP")
    assert instance.encode.call_count == 258


@pytest.mark.parametrize("vector", [[0., 0., 0.], [float("nan"), 1., 0.], [float("inf"), 0., 0.], [1., 2.]])
def test_invalid_model_output_is_rejected(settings, model, vector):
    instance, _ = model
    instance.encode.side_effect = None
    instance.encode.return_value = np.array([vector])
    service = EmbeddingService(settings)
    with pytest.raises(ValueError, match="vector"):
        service.query("accounting")
    assert not service._queries


def test_failed_batch_count_and_model_errors_do_not_create_fallback_embeddings(settings, model):
    instance, _ = model
    instance.encode.side_effect = None
    instance.encode.return_value = np.array([[1., 0., 0.]])
    service = EmbeddingService(settings)
    with pytest.raises(ValueError, match="batch length"):
        service.documents(["nurse", "accountant"])
    instance.encode.side_effect = RuntimeError("model failure")
    with pytest.raises(RuntimeError, match="model failure"):
        service.query("nurse")
    assert not service._queries


@pytest.mark.parametrize("text", ["", "  ", None, 4])
def test_invalid_text_is_rejected_before_inference(settings, model, text):
    instance, _ = model
    service = EmbeddingService(settings)
    with pytest.raises(ValueError, match="nonempty"):
        service.query(text)
    with pytest.raises(ValueError, match="nonempty"):
        service.documents([text])
    assert service.documents([]) == []
    instance.encode.assert_not_called()


def test_fingerprint_changes_when_model_revision_changes(settings, model):
    instance, _ = model
    first = EmbeddingService(settings).fingerprint
    instance._first_module.return_value.auto_model.config._commit_hash = "new-model-commit"
    assert EmbeddingService(settings).fingerprint != first


def test_document_representation_keeps_structured_context_before_bounded_description():
    entry = SimpleNamespace(
        job=SimpleNamespace(
            title="Điều dưỡng", skills=["Chăm sóc người bệnh"], company="Bệnh viện demo", location="Đà Nẵng",
            level="Junior", mode="Onsite", description="Nội dung dài " * 5000,
        ),
        keywords=["chăm sóc sức khỏe"],
    )
    text = document_text(entry)
    assert len(text) == 8000
    assert text.startswith("Title: Điều dưỡng\nSkills: Chăm sóc người bệnh")
    assert "Keywords: chăm sóc sức khỏe" in text
    assert "Location: Đà Nẵng" in text
    assert "Level: Junior; Work mode: Onsite" in text
    assert "Description: Nội dung dài" in text
