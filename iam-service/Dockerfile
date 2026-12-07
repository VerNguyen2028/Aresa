# syntax=docker/dockerfile:1.7
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN --mount=type=cache,target=/root/.gradle chmod +x gradlew && ./gradlew --no-daemon dependencies

COPY src src
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon bootJar -x test \
    && find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' -exec cp {} /workspace/app.jar \; \
    && test -f /workspace/app.jar

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -g 10001 -S appgroup \
    && adduser -u 10001 -S appuser -G appgroup

COPY --from=build /workspace/app.jar /app/app.jar

ARG SERVER_PORT=8081
ARG KEYCLOAK_ISSUER_URI=http://localhost:8080/realms/demo
ARG KEYCLOAK_CLIENT_ID=demo-bff-app
ARG KEYCLOAK_CLIENT_SECRET=demo-bff-secret-local
ARG KEYCLOAK_IDP_HINT=google
ARG APP_DB_URL=jdbc:postgresql://localhost:5432/app_db
ARG APP_DB_USERNAME=bff_app
ARG APP_DB_PASSWORD=bff_app
ARG JPA_DDL_AUTO=update
ARG REDIS_HOST=localhost
ARG REDIS_PORT=6379
ARG REDIS_PASSWORD=
ARG REDIS_SSL=false
ARG REDIS_CONFIGURE_ACTION=none
ARG COOKIE_SECURE=false
ARG DOWNSTREAM_API_URL=

ENV SERVER_PORT=${SERVER_PORT} \
    KEYCLOAK_ISSUER_URI=${KEYCLOAK_ISSUER_URI} \
    KEYCLOAK_CLIENT_ID=${KEYCLOAK_CLIENT_ID} \
    KEYCLOAK_CLIENT_SECRET=${KEYCLOAK_CLIENT_SECRET} \
    KEYCLOAK_IDP_HINT=${KEYCLOAK_IDP_HINT} \
    APP_DB_URL=${APP_DB_URL} \
    APP_DB_USERNAME=${APP_DB_USERNAME} \
    APP_DB_PASSWORD=${APP_DB_PASSWORD} \
    JPA_DDL_AUTO=${JPA_DDL_AUTO} \
    REDIS_HOST=${REDIS_HOST} \
    REDIS_PORT=${REDIS_PORT} \
    REDIS_PASSWORD=${REDIS_PASSWORD} \
    REDIS_SSL=${REDIS_SSL} \
    REDIS_CONFIGURE_ACTION=${REDIS_CONFIGURE_ACTION} \
    COOKIE_SECURE=${COOKIE_SECURE} \
    DOWNSTREAM_API_URL=${DOWNSTREAM_API_URL}

USER 10001:10001
EXPOSE 8081

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
