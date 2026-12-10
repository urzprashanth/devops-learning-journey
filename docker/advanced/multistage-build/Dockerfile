#stage 1: build
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

COPY HelloDocker.java .

RUN javac --add-modules jdk.httpserver HelloDocker.java


#stage 2: runtime

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/HelloDocker.class .

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]