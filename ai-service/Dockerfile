# syntax=docker/dockerfile:1.7
FROM --platform=$BUILDPLATFORM python:3.12-slim AS build
WORKDIR /tmp

ARG TARGETARCH
COPY requirements.txt .
RUN --mount=type=cache,target=/root/.cache/pip \
    ARCH_TAG=$([ "$TARGETARCH" = "arm64" ] && echo "aarch64" || echo "x86_64") && \
    pip install --no-compile --only-binary=:all: \
      --platform "manylinux_2_28_${ARCH_TAG}" \
      --platform "manylinux_2_27_${ARCH_TAG}" \
      --platform "manylinux_2_17_${ARCH_TAG}" \
      --platform "manylinux2014_${ARCH_TAG}" \
      --implementation cp --python-version 3.12 \
      --target /deps \
      -r requirements.txt

FROM python:3.12-slim AS runtime
WORKDIR /app

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

RUN useradd --create-home --shell /usr/sbin/nologin appuser && \
    mkdir -p /app/data && chown -R appuser:appuser /app

COPY --from=build /deps /usr/local/lib/python3.12/site-packages
COPY --chown=appuser:appuser app ./app

ARG HOST=0.0.0.0
ARG PORT=8089
ARG JOB_SEARCH_API_URL=http://job-search-service:8080
ARG PRO_API_URL=http://pro-service:8081
ARG REC_API_URL=http://rec-service:8083
ARG JWT_ISSUER_URI=https://aresa.tech/iam
ARG JWT_AUDIENCE=aresa-api
ARG JWT_HMAC_SECRET_BASE64=
ARG LLM_BASE_URL=
ARG LLM_MODEL=gpt-4o-mini
ARG DB_URL=sqlite:////app/data/ai_service.db
ARG CORS_ALLOWED_ORIGINS=https://aresa.tech,https://www.aresa.tech,http://localhost:3000,http://127.0.0.1:3000

ENV HOST=${HOST} \
    PORT=${PORT} \
    JOB_SEARCH_API_URL=${JOB_SEARCH_API_URL} \
    PRO_API_URL=${PRO_API_URL} \
    REC_API_URL=${REC_API_URL} \
    JWT_ISSUER_URI=${JWT_ISSUER_URI} \
    JWT_AUDIENCE=${JWT_AUDIENCE} \
    JWT_HMAC_SECRET_BASE64=${JWT_HMAC_SECRET_BASE64} \
    LLM_BASE_URL=${LLM_BASE_URL} \
    LLM_MODEL=${LLM_MODEL} \
    DB_URL=${DB_URL} \
    CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS}

USER appuser
EXPOSE 8089
CMD ["python", "-m", "app"]
