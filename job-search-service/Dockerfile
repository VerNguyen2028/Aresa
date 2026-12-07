# syntax=docker/dockerfile:1.7
FROM --platform=$BUILDPLATFORM python:3.12-slim AS build
WORKDIR /tmp

ARG TARGETARCH
ARG INSTALL_EMBEDDINGS=false
COPY requirements.txt .
RUN --mount=type=cache,target=/root/.cache/pip \
    ARCH_TAG=$([ "$TARGETARCH" = "arm64" ] && echo "aarch64" || echo "x86_64") && \
    if [ "$INSTALL_EMBEDDINGS" = "true" ]; then \
      REQ=requirements.txt; \
      EXTRA="--extra-index-url https://download.pytorch.org/whl/cpu"; \
    else \
      grep -vE '^(torch|sentence-transformers)==' requirements.txt > /tmp/requirements-fast.txt; \
      REQ=/tmp/requirements-fast.txt; \
      EXTRA=""; \
    fi && \
    pip install --no-compile --only-binary=:all: \
      --platform "manylinux_2_28_${ARCH_TAG}" \
      --platform "manylinux_2_27_${ARCH_TAG}" \
      --platform "manylinux_2_17_${ARCH_TAG}" \
      --platform "manylinux2014_${ARCH_TAG}" \
      --implementation cp --python-version 3.12 \
      --target /deps \
      $EXTRA -r "$REQ"

FROM python:3.12-slim AS runtime
WORKDIR /app

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

COPY --from=build /deps /usr/local/lib/python3.12/site-packages
COPY app ./app
COPY data ./data
COPY static ./static

ARG HOST=0.0.0.0
ARG PORT=8080
ARG CATALOG_SOURCE=rec-api
ARG REC_API_URL=http://127.0.0.1:8083
ARG ORG_API_URL=http://127.0.0.1:8082
ARG DB_HOST=localhost
ARG DB_PORT=5432
ARG DB_NAME=aresa
ARG DB_USERNAME=aresa_search
ARG DB_PASSWORD=postgres
ARG EMBEDDING_ENABLED=false
ARG SEARCH_INDEX_PATH=/tmp/aresa-search-index
ARG CORS_ALLOWED_ORIGINS=https://aresa.tech,https://www.aresa.tech,http://localhost:3000,http://127.0.0.1:3000

ENV HOST=${HOST} \
    PORT=${PORT} \
    CATALOG_SOURCE=${CATALOG_SOURCE} \
    REC_API_URL=${REC_API_URL} \
    ORG_API_URL=${ORG_API_URL} \
    DB_HOST=${DB_HOST} \
    DB_PORT=${DB_PORT} \
    DB_NAME=${DB_NAME} \
    DB_USERNAME=${DB_USERNAME} \
    DB_PASSWORD=${DB_PASSWORD} \
    EMBEDDING_ENABLED=${EMBEDDING_ENABLED} \
    SEARCH_INDEX_PATH=${SEARCH_INDEX_PATH} \
    CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS}

EXPOSE 8080
CMD ["python", "-m", "app"]
