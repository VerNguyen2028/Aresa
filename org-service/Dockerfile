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

ARG PORT=8082
ARG DB_HOST=localhost
ARG DB_PORT=5432
ARG DB_NAME=aresa_org
ARG DB_USERNAME=aresa_org
ARG DB_PASSWORD=postgres
ARG SPRING_JPA_HIBERNATE_DDL_AUTO=validate
ARG SQL_INIT_MODE=always
ARG JWT_ISSUER_URI=
ARG JWT_JWK_SET_URI=
ARG JWT_HMAC_SECRET_BASE64=
ARG JWT_AUDIENCE=aresa
ARG CORS_ALLOWED_ORIGINS=http://localhost:3000,http://127.0.0.1:3000
ARG MED_API_URL=http://med-service:8086
ARG MED_INTERNAL_TOKEN=aresa-internal-med-service-token-2026

ENV PORT=${PORT} \
    DB_HOST=${DB_HOST} \
    DB_PORT=${DB_PORT} \
    DB_NAME=${DB_NAME} \
    DB_USERNAME=${DB_USERNAME} \
    DB_PASSWORD=${DB_PASSWORD} \
    SPRING_JPA_HIBERNATE_DDL_AUTO=${SPRING_JPA_HIBERNATE_DDL_AUTO} \
    SQL_INIT_MODE=${SQL_INIT_MODE} \
    JWT_ISSUER_URI=${JWT_ISSUER_URI} \
    JWT_JWK_SET_URI=${JWT_JWK_SET_URI} \
    JWT_HMAC_SECRET_BASE64=${JWT_HMAC_SECRET_BASE64} \
    JWT_AUDIENCE=${JWT_AUDIENCE} \
    CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS} \
    MED_API_URL=${MED_API_URL} \
    MED_INTERNAL_TOKEN=${MED_INTERNAL_TOKEN}

EXPOSE 8082
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
