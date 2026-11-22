from pydantic import BaseModel

from app.domain.model import Job


class SearchResponse(BaseModel):
    query: str
    items: list[Job]
    total: int
    page: int
    size: int
    totalPages: int
    nextCursor: str | None
    searchMode: str
    totalRelation: str


class Suggestion(BaseModel):
    id: str
    title: str
    company: str
    location: str


class SuggestionsResponse(BaseModel):
    query: str
    suggestions: list[Suggestion]
