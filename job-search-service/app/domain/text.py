"""Text preparation shared by search and indexing."""

import re
import unicodedata

from app.domain.model import CatalogEntry


def normalize(text: str) -> str:
    folded = unicodedata.normalize("NFD", text.casefold().replace("đ", "d"))
    folded = "".join(c for c in folded if unicodedata.category(c) != "Mn")
    # Protect symbols before the full-text tokenizer splits punctuation.
    folded = re.sub(r"c\+\+", " techcplusplus ", folded)
    folded = re.sub(r"c#", " techcsharp ", folded)
    folded = re.sub(r"\.net\b", " techdotnet ", folded)
    folded = re.sub(r"(?<=\w)\.(?=\w)", "", folded)
    return " ".join(re.findall(r"[^\W_]+", folded))


def document_text(entry: CatalogEntry) -> str:
    job = entry.job
    heading = "\n".join((
        f"Title: {job.title}",
        f"Skills: {', '.join(job.skills)}",
        f"Keywords: {', '.join(entry.keywords)}",
        f"Company: {job.company}",
        f"Location: {job.location}",
        f"Level: {job.level}; Work mode: {job.mode}",
    ))
    # shortcut: one 512-token vector represents each job; add chunk retrieval if long-description recall is insufficient.
    return (heading + "\nDescription: " + job.description)[:8000]
