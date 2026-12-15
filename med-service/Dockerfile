# syntax=docker/dockerfile:1.7
FROM --platform=$BUILDPLATFORM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:resolve dependency:resolve-plugins || true

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -Dmaven.test.skip=true package \
    && find target -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' ! -name '*.original' -exec cp {} /workspace/app.jar \; \
    && test -f /workspace/app.jar

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

COPY --from=build /workspace/app.jar /app/app.jar

ARG SERVER_PORT=8086
ARG SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/meddb
ARG POSTGRES_USERNAME=postgres
ARG POSTGRES_PASSWORD=postgres
ARG SPRING_JPA_HIBERNATE_DDL_AUTO=update
ARG CORS_ALLOWED_ORIGINS=https://aresa.tech,https://www.aresa.tech,http://localhost:3000,http://127.0.0.1:3000
ARG AZURE_STORAGE_CONNECTION_STRING=
ARG AZURE_STORAGE_ACCOUNT_NAME=
ARG AZURE_STORAGE_ACCOUNT_KEY=
ARG AZURE_STORAGE_ENDPOINT=
ARG AZURE_STORAGE_CONTAINER=aresa-media
ARG MED_LOCAL_STORAGE_DIR=/var/tmp/aresa-med-blobs
ARG MED_INTERNAL_TOKEN=aresa-internal-med-service-token-2026
ARG JWT_ISSUER_URI=
ARG JWT_JWK_SET_URI=
ARG JWT_HMAC_SECRET_BASE64=
ARG JWT_AUDIENCE=aresa-api

ENV SERVER_PORT=${SERVER_PORT} \
    SPRING_DATASOURCE_URL=${SPRING_DATASOURCE_URL} \
    POSTGRES_USERNAME=${POSTGRES_USERNAME} \
    POSTGRES_PASSWORD=${POSTGRES_PASSWORD} \
    SPRING_JPA_HIBERNATE_DDL_AUTO=${SPRING_JPA_HIBERNATE_DDL_AUTO} \
    CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS} \
    AZURE_STORAGE_CONNECTION_STRING=${AZURE_STORAGE_CONNECTION_STRING} \
    AZURE_STORAGE_ACCOUNT_NAME=${AZURE_STORAGE_ACCOUNT_NAME} \
    AZURE_STORAGE_ACCOUNT_KEY=${AZURE_STORAGE_ACCOUNT_KEY} \
    AZURE_STORAGE_ENDPOINT=${AZURE_STORAGE_ENDPOINT} \
    AZURE_STORAGE_CONTAINER=${AZURE_STORAGE_CONTAINER} \
    MED_LOCAL_STORAGE_DIR=${MED_LOCAL_STORAGE_DIR} \
    MED_INTERNAL_TOKEN=${MED_INTERNAL_TOKEN} \
    JWT_ISSUER_URI=${JWT_ISSUER_URI} \
    JWT_JWK_SET_URI=${JWT_JWK_SET_URI} \
    JWT_HMAC_SECRET_BASE64=${JWT_HMAC_SECRET_BASE64} \
    JWT_AUDIENCE=${JWT_AUDIENCE}

EXPOSE 8086
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
