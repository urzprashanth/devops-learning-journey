# syntax=docker/dockerfile:1

ARG JAVA_VERSION=21

FROM maven:3.9-eclipse-temurin-${JAVA_VERSION} AS build

WORKDIR /app

COPY pom.xml .

RUN --mount=type=cache,target=/root/.m2 mvn dependency:go-offline

COPY src ./src

RUN --mount=type=cache,target=/root/.m2 mvn package -DskipTests

FROM eclipse-temurin:21-jre

ENV APP_ENV=development

WORKDIR /app

COPY --from=build /app/target/maven-docker-app-1.0.0.jar app.jar

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "-jar", "app.jar"]