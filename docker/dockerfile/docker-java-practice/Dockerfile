
# 1. Select the base image
FROM eclipse-temurin:21-jdk

# 2. Set working directory inside container
WORKDIR /app

# 3. Copy Java source code into container
COPY src/HelloDocker.java .

# 4. Compile Java application
RUN javac --add-modules jdk.httpserver HelloDocker.java

# 5. Document the application port
EXPOSE 8080

# 6. Start Java application
CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]