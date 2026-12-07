import asyncio
import logging
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, JSONResponse
from starlette.exceptions import HTTPException

from app.config import Settings
from app.adapters.inbound.http import router
from app.application.ports import SearchUseCases
from app.application.search import SearchInputError, SearchService, SearchUnavailable


log = logging.getLogger(__name__)


def problem(status, detail, path):
    titles = {400: "Bad Request", 403: "Forbidden", 404: "Not Found", 503: "Service Unavailable"}
    return JSONResponse(status_code=status, media_type="application/problem+json",
                        content={"type": "about:blank", "title": titles.get(status, "Request Failed"),
                                 "status": status, "detail": detail, "instance": path})


def create_app(settings: Settings | None = None, service: SearchUseCases | None = None):
    settings = settings or Settings()

    @asynccontextmanager
    async def lifespan(application):
        repository = None
        stop_refresh = asyncio.Event()
        refresh_task = None
        if service is None:
            from app.indexer import open_index, refresh_rec_index
            repository = await asyncio.to_thread(open_index, settings)
            application.state.service = SearchService(repository, settings)

            if settings.catalog_source == "rec-api":
                async def refresh_catalog():
                    nonlocal repository
                    while not stop_refresh.is_set():
                        try:
                            updated = await asyncio.to_thread(refresh_rec_index, settings, repository)
                            if updated is not repository:
                                # Requests already in progress retain their immutable snapshot.
                                application.state.service = SearchService(updated, settings)
                                repository = updated
                                log.info("REC/ORG search snapshot updated: %s", updated.generation)
                        except Exception as error:
                            log.warning("REC/ORG search refresh failed (%s); keeping current snapshot",
                                        type(error).__name__)
                        try:
                            await asyncio.wait_for(stop_refresh.wait(), settings.rec_refresh_interval_seconds)
                        except TimeoutError:
                            pass

                refresh_task = asyncio.create_task(refresh_catalog())
        else:
            application.state.service = service
        try:
            yield
        finally:
            stop_refresh.set()
            if refresh_task is not None:
                await refresh_task
            if repository is not None and callable(getattr(repository, "close", None)):
                repository.close()

    application = FastAPI(title="Aresa Job Search", version="1.0.0", lifespan=lifespan)
    origins = [origin.strip() for origin in settings.cors_allowed_origins.split(",") if origin.strip()]
    application.add_middleware(CORSMiddleware, allow_origins=origins, allow_credentials=True,
                               allow_methods=["GET", "OPTIONS"],
                               allow_headers=["Content-Type", "Accept", "Authorization", "X-XSRF-TOKEN"])

    @application.middleware("http")
    async def origin_guard(request: Request, call_next):
        origin = request.headers.get("origin")
        if origin is not None and origin not in origins:
            return problem(403, "Origin không được phép.", request.url.path)
        return await call_next(request)

    @application.exception_handler(RequestValidationError)
    async def invalid_request(request, error):
        return problem(400, "Tham số tìm kiếm không hợp lệ.", request.url.path)

    @application.exception_handler(SearchInputError)
    async def invalid_search(request, error):
        return problem(400, str(error), request.url.path)

    @application.exception_handler(SearchUnavailable)
    async def unavailable(request, error):
        return problem(503, "Dịch vụ tìm kiếm tạm thời không khả dụng. Vui lòng thử lại.", request.url.path)

    @application.exception_handler(HTTPException)
    async def http_error(request, error):
        return problem(error.status_code, str(error.detail), request.url.path)

    @application.get("/", include_in_schema=False)
    def demo():
        path = Path(__file__).resolve().parent.parent / "static" / "index.html"
        return FileResponse(path) if path.is_file() else {"service": "job-search-service", "docs": "/docs"}

    application.include_router(router)
    return application


app = create_app()
