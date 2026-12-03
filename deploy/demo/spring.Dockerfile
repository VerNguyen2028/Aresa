FROM maven:3.9-eclipse-temurin-21 AS build
ARG SERVICE
WORKDIR /src
COPY ${SERVICE}/pom.xml .
COPY ${SERVICE}/src ./src
RUN mvn -B -DskipTests package && cp target/*.jar /app.jar

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app.jar ./app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
