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

ARG SERVER_PORT=8084
ARG BIND_ADDRESS=0.0.0.0
ARG SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/fedb
ARG SPRING_DATASOURCE_USERNAME=postgres
ARG POSTGRES_PASSWORD=postgres
ARG PRO_API_URL=http://pro-service:8081
ARG ORG_BASE_URL=http://org-service:8082
ARG SQL_INIT_MODE=always
ARG JWT_ISSUER_URI=
ARG JWT_JWK_SET_URI=
ARG JWT_HMAC_SECRET_BASE64=
ARG JWT_AUDIENCE=aresa-api
ARG CORS_ALLOWED_ORIGINS=https://aresa.tech,https://www.aresa.tech,http://localhost:3000,http://127.0.0.1:3000
ARG SPRING_RABBITMQ_HOST=localhost
ARG SPRING_RABBITMQ_PORT=5672
ARG SPRING_RABBITMQ_USERNAME=guest
ARG SPRING_RABBITMQ_PASSWORD=guest
ARG FE_RABBIT_ENABLED=true

ENV SERVER_PORT=${SERVER_PORT} \
    BIND_ADDRESS=${BIND_ADDRESS} \
    SPRING_DATASOURCE_URL=${SPRING_DATASOURCE_URL} \
    SPRING_DATASOURCE_USERNAME=${SPRING_DATASOURCE_USERNAME} \
    POSTGRES_PASSWORD=${POSTGRES_PASSWORD} \
    PRO_API_URL=${PRO_API_URL} \
    ORG_BASE_URL=${ORG_BASE_URL} \
    SQL_INIT_MODE=${SQL_INIT_MODE} \
    JWT_ISSUER_URI=${JWT_ISSUER_URI} \
    JWT_JWK_SET_URI=${JWT_JWK_SET_URI} \
    JWT_HMAC_SECRET_BASE64=${JWT_HMAC_SECRET_BASE64} \
    JWT_AUDIENCE=${JWT_AUDIENCE} \
    CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS} \
    SPRING_RABBITMQ_HOST=${SPRING_RABBITMQ_HOST} \
    SPRING_RABBITMQ_PORT=${SPRING_RABBITMQ_PORT} \
    SPRING_RABBITMQ_USERNAME=${SPRING_RABBITMQ_USERNAME} \
    SPRING_RABBITMQ_PASSWORD=${SPRING_RABBITMQ_PASSWORD} \
    FE_RABBIT_ENABLED=${FE_RABBIT_ENABLED}

EXPOSE 8084
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
