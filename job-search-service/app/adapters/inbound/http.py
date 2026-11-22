from typing import Annotated

from fastapi import APIRouter, Depends, HTTPException, Path, Query, Request, Response

from app.application.dto import SearchResponse, SuggestionsResponse
from app.application.ports import SearchUseCases
from app.application.search import SearchUnavailable
from app.domain.model import Job

router = APIRouter(prefix="/api/v1")


def use_cases(request: Request) -> SearchUseCases:
    return request.app.state.service


Search = Annotated[SearchUseCases, Depends(use_cases)]


@router.get("/jobs", response_model=SearchResponse)
def search(service: Search,
           q: Annotated[str, Query(max_length=120)] = "",
           location: Annotated[str, Query(max_length=80)] = "",
           mode: Annotated[str, Query(pattern="(?i)^(hybrid|onsite|remote)?$")] = "",
           page: Annotated[int, Query(ge=0, le=9223372036854775807)] = 0,
           size: Annotated[int, Query(ge=1, le=50)] = 10,
           cursor: Annotated[str, Query(max_length=1024)] = ""):
    return service.search(q, location, mode, page, size, cursor)


@router.get("/jobs/suggestions", response_model=SuggestionsResponse)
def suggest(service: Search,
            q: Annotated[str, Query(max_length=120)] = "",
            limit: Annotated[int, Query(ge=1, le=20)] = 6):
    return service.suggest(q, limit)


@router.get("/jobs/{job_id}", response_model=Job)
def detail(service: Search, job_id: Annotated[str, Path(min_length=1, max_length=128)]):
    job = service.find_by_id(job_id)
    if job is None:
        raise HTTPException(status_code=404, detail="Không tìm thấy công việc.")
    return job


@router.get("/health")
def health(service: Search):
    return {"status": "UP", "service": "job-search-service", "searchMode": service.mode}


@router.get("/health/ready")
def readiness(service: Search, response: Response):
    try:
        service.check_index()
    except SearchUnavailable:
        response.status_code = 503
        return {**health(service), "status": "DOWN"}
    return health(service)
