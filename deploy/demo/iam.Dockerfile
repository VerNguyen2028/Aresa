FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY iam-service/gradlew iam-service/build.gradle iam-service/settings.gradle ./
COPY iam-service/gradle ./gradle
COPY iam-service/src ./src
RUN sed -i 's/\r$//' gradlew && sh gradlew --no-daemon bootJar && cp build/libs/*.jar /app.jar

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app.jar ./app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
