# syntax=docker/dockerfile:1.7
# gov-service: image ARM64 nhỏ nhất theo hướng JVM tùy biến (jlink) trên Alpine.
# Build:  docker buildx build --platform linux/arm64 -t aresa/gov-service:latest --load .

############################ Stage 1: build + jlink ############################
FROM --platform=$TARGETPLATFORM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /src

# Cache dependency riêng để đổi code không phải tải lại thư viện
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -Dmaven.test.skip=true package \
 && java -Djarmode=tools -jar target/*.jar extract --destination /extracted

# Chỉ lấy đúng các module JDK mà app + thư viện thật sự dùng
RUN APP=$(ls /extracted/*.jar) \
 && MODS=$(jdeps --ignore-missing-deps -q --recursive --multi-release 21 \
        --print-module-deps --class-path "/extracted/lib/*" "$APP") \
 && jlink \
      --add-modules "${MODS},java.sql,java.naming,java.management,java.xml,java.security.jgss,jdk.crypto.ec,jdk.unsupported,jdk.zipfs" \
      --strip-debug --no-man-pages --no-header-files --compress=zip-9 \
      --output /jre \
 && mv "$APP" /extracted/app.jar

############################ Stage 2: runtime ##################################
FROM --platform=$TARGETPLATFORM alpine:3.20
RUN addgroup -S app && adduser -S -G app app
COPY --from=build /jre /opt/jre
COPY --from=build --chown=app:app /extracted /app
USER app
WORKDIR /app
ENV PATH=/opt/jre/bin:$PATH \
    JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:MaxRAMPercentage=70 -XX:TieredStopAtLevel=1 -Xss512k -XX:-UsePerfData" \
    SPRING_JPA_OPEN_IN_VIEW=false
EXPOSE 8085
# DB/credential truyền lúc chạy: SPRING_DATASOURCE_URL, POSTGRES_USERNAME, POSTGRES_PASSWORD
ENTRYPOINT ["java","-jar","/app/app.jar"]
