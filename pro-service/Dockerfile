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

ARG SERVER_PORT=8081
ARG BIND_ADDRESS=0.0.0.0
ARG SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/prodb
ARG SPRING_DATASOURCE_USERNAME=postgres
ARG POSTGRES_PASSWORD=postgres
ARG SPRING_JPA_HIBERNATE_DDL_AUTO=update
ARG JWT_ISSUER_URI=
ARG JWT_JWK_SET_URI=
ARG JWT_HMAC_SECRET_BASE64=
ARG JWT_AUDIENCE=aresa-api
ARG CORS_ALLOWED_ORIGINS=https://aresa.tech,https://www.aresa.tech,http://localhost:3000,http://127.0.0.1:3000
ARG MED_API_URL=http://med-service:8086
ARG MED_INTERNAL_TOKEN=aresa-internal-med-service-token-2026

ENV SERVER_PORT=${SERVER_PORT} \
    BIND_ADDRESS=${BIND_ADDRESS} \
    SPRING_DATASOURCE_URL=${SPRING_DATASOURCE_URL} \
    SPRING_DATASOURCE_USERNAME=${SPRING_DATASOURCE_USERNAME} \
    POSTGRES_PASSWORD=${POSTGRES_PASSWORD} \
    SPRING_JPA_HIBERNATE_DDL_AUTO=${SPRING_JPA_HIBERNATE_DDL_AUTO} \
    JWT_ISSUER_URI=${JWT_ISSUER_URI} \
    JWT_JWK_SET_URI=${JWT_JWK_SET_URI} \
    JWT_HMAC_SECRET_BASE64=${JWT_HMAC_SECRET_BASE64} \
    JWT_AUDIENCE=${JWT_AUDIENCE} \
    CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS} \
    MED_API_URL=${MED_API_URL} \
    MED_INTERNAL_TOKEN=${MED_INTERNAL_TOKEN}

EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
