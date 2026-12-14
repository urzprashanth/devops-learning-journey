# Docker Advanced – Session 2: Maven Multi-Stage Builds

## 1. Objective

Learn how to build a Java application using Maven and package it into a JAR file using Docker multi-stage builds.

### Previous session vs current session

| Previous session | Current session |
|---|---|
| Direct Java compilation using javac | Maven-based compilation |
| `.class` file copied | JAR file copied |
| JDK build stage | Maven + JDK build stage |
| JRE runtime stage | JRE runtime stage |

## 2. What is Maven?

Maven is a Java build automation and dependency management tool.

It helps with:
- Compiling Java source code.
- Managing external dependencies.
- Running unit tests.
- Packaging applications into JAR/WAR files.
- Managing project build configurations.

The main Maven configuration file is `pom.xml`.

## 3. Maven Project Structure

```text
maven-multistage/
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── example/
│                   └── HelloDocker.java
├── pom.xml
└── Dockerfile
```

| File/Directory | Purpose |
|---|---|
| `src/main/java` | Java source code |
| `pom.xml` | Maven configuration |
| `Dockerfile` | Docker build instructions |
| `target/` | Generated build output, including JAR |

## 4. Java Application

File: `src/main/java/com/example/HelloDocker.java`

```java
package com.example;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.io.OutputStream;

public class HelloDocker {

    public static void main(String[] args) throws Exception {

        HttpServer server =
            HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/", exchange -> {

            String response =
                "Hello from Maven Multi-Stage Docker Build!";

            exchange.sendResponseHeaders(200, response.length());

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes());
            }
        });

        server.start();

        System.out.println(
            "Maven Java application started on port 8080"
        );
    }
}
```

## 5. Maven Configuration – pom.xml

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">

    <modelVersion>4.0.0</modelVersion>

    <groupId>com.example</groupId>
    <artifactId>maven-docker-app</artifactId>
    <version>1.0.0</version>

    <properties>
        <maven.compiler.release>21</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration>
                    <compilerArgs>
                        <arg>--add-modules</arg>
                        <arg>jdk.httpserver</arg>
                    </compilerArgs>
                </configuration>
            </plugin>

            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-jar-plugin</artifactId>
                <version>3.4.2</version>
                <configuration>
                    <archive>
                        <manifest>
                            <mainClass>com.example.HelloDocker</mainClass>
                        </manifest>
                    </archive>
                </configuration>
            </plugin>
        </plugins>
    </build>

</project>
```

### Important Maven elements

| Element | Explanation |
|---|---|
| `groupId` | Identifies the project or organization |
| `artifactId` | Application/project name |
| `version` | Project version |
| `maven.compiler.release` | Java compilation target |
| `maven-compiler-plugin` | Compiles Java source code |
| `maven-jar-plugin` | Packages compiled classes into a JAR |
| `mainClass` | Specifies the application's entry point in the JAR manifest |

## 6. Maven Multi-Stage Dockerfile

File: `Dockerfile`

```dockerfile
# Stage 1: Build the Java application
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven configuration
COPY pom.xml .

# Copy Java source code
COPY src ./src

# Compile and package the application
RUN mvn clean package -DskipTests


# Stage 2: Run the application
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy only the generated JAR from the build stage
COPY --from=build /app/target/maven-docker-app-1.0.0.jar app.jar

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "-jar", "app.jar"]
```

### Stage 1: Build stage

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
```

Contains:
- Maven
- JDK 21
- Java compiler (`javac`)
- Build tools

```dockerfile
RUN mvn clean package -DskipTests
```

Maven performs the following:
1. Cleans previous build output.
2. Compiles Java source code.
3. Packages compiled classes into a JAR.
4. Places the JAR inside the `target/` directory.

Generated JAR:

```text
/app/target/maven-docker-app-1.0.0.jar
```

### Stage 2: Runtime stage

```dockerfile
FROM eclipse-temurin:21-jre
```

Contains the Java runtime required to execute the application.

It does not need:
- Maven
- Java compiler
- Java source code

### Important COPY instruction

```dockerfile
COPY --from=build /app/target/maven-docker-app-1.0.0.jar app.jar
```

Explanation:

| Part | Meaning |
|---|---|
| `--from=build` | Copy from the build stage |
| `/app/target/...jar` | Source JAR location |
| `app.jar` | Destination filename inside the runtime image |

Only the required JAR is copied into the final image.

## 7. Build Docker Image

Navigate to the project directory:

```bash
cd ~/devops-learning-journey/docker/advanced/maven-multistage
```

Build:

```bash
docker build -t maven-java-app:v1 .
```

Verify:

```bash
docker images maven-java-app
```

## 8. Verify Final Image Contents

Command:

```bash
docker run --rm --entrypoint sh maven-java-app:v1 -c "ls -lh /app"
```

Explanation:

| Command | Purpose |
|---|---|
| `docker run` | Creates and starts a new container |
| `--rm` | Automatically removes container after it exits |
| `--entrypoint sh` | Overrides the image's normal startup command and starts shell |
| `maven-java-app:v1` | Image name and tag |
| `-c` | Executes the supplied command string through the shell |
| `ls` | Lists files |
| `-l` | Long listing format |
| `-h` | Human-readable file sizes |
| `/app` | Directory to inspect |

Expected output includes:

```text
app.jar
```

**Important:** `/app/target` will not exist in the final runtime image. It belongs to the build stage and was not copied into the runtime stage.

## 9. Run the Container

```bash
docker run -d \
  --name maven-java-test \
  -p 8083:8080 \
  maven-java-app:v1
```

Check running container:

```bash
docker ps
```

Check logs:

```bash
docker logs maven-java-test
```

Test application:

```bash
curl http://localhost:8083
```

Expected response:

```text
Hello from Maven Multi-Stage Docker Build!
```

## 10. Verify Runtime Image

Check Java:

```bash
docker exec maven-java-test java -version
```

Expected: Java 21 runtime version.

Check Java compiler:

```bash
docker exec maven-java-test javac -version
```

Expected: executable not found.

Check Maven:

```bash
docker exec maven-java-test mvn -version
```

Expected: executable not found.

### Why do javac and Maven commands fail?

This is expected.

The final image uses:

```dockerfile
FROM eclipse-temurin:21-jre
```

It contains the Java runtime but not the JDK compiler or Maven.

The build stage is not included in the final image filesystem.

This confirms that our multi-stage build is working as intended.

## 11. Docker Image Naming and Retagging

If an image is built with an incorrect name, we can create a new tag without rebuilding.

Example:

```bash
docker tag mavaen-java-app:v1 maven-java-app:v1
```

Verify:

```bash
docker images
```

Remove the incorrect tag:

```bash
docker rmi mavaen-java-app:v1
```

Important:
- `docker tag` creates another tag pointing to the same image.
- `docker rmi` removes an image reference/tag; image layers are retained while referenced elsewhere.
- `docker build -t` builds and tags an image.

## 12. Docker run vs Docker exec

### docker run

Creates and starts a new container from an image.

Example:

```bash
docker run -d --name myapp maven-java-app:v1
```

### docker exec

Executes a command inside an already-running container.

Example:

```bash
docker exec myapp java -version
```

Difference:

| docker run | docker exec |
|---|---|
| Creates a new container | Uses an existing running container |
| Starts the container's main process | Runs an additional process inside it |
| Uses image configuration unless overridden | Does not replace the main process |

## 13. Understanding --entrypoint sh and -c

Example:

```bash
docker run --rm --entrypoint sh maven-java-app:v1 -c "ls -lh /app"
```

Normally, the Dockerfile contains:

```dockerfile
CMD ["java", "--add-modules", "jdk.httpserver", "-jar", "app.jar"]
```

But `--entrypoint sh` overrides the normal executable.

The container starts the shell instead of Java.

`-c` tells the shell to execute the supplied command string.

The shell executes:

```bash
ls -lh /app
```

After the command completes, the shell exits, and the container stops.

### What happens without --rm?

Without `--rm`, the container still stops after its main process exits, but the stopped container remains available.

Check it using:

```bash
docker ps -a
```

Remove it manually:

```bash
docker rm <container_id>
```

### Important container lifecycle concept

A container's lifecycle depends on its main process (PID 1).

- Main process running: container is running.
- Main process exits: container stops.
- `--rm`: automatically removes the stopped container.

## 14. Useful Inspection Commands

```bash
# List images
docker images

# List running containers
docker ps

# List all containers, including stopped ones
docker ps -a

# Inspect container logs
docker logs maven-java-test

# Inspect image details
docker inspect maven-java-app:v1

# Inspect image layers
docker history maven-java-app:v1

# Remove test container
docker rm -f maven-java-test
```

## 15. Key Learnings

- Maven automates Java compilation, dependency management and packaging.
- `pom.xml` defines Maven project configuration.
- `mvn clean package` generates the application JAR.
- Multi-stage builds separate build tools from runtime requirements.
- `COPY --from=build` transfers selected artifacts from a previous stage.
- JRE is sufficient to run the packaged Java application.
- `--entrypoint` overrides the image's configured startup executable.
- `--rm` removes a container after it exits.
- Container lifecycle depends on its main process.
- Docker image tagging does not require rebuilding.

## 16. Next Learning Topics

1. Docker ARG vs ENV.
2. Build-time variables vs runtime environment variables.
3. Docker layer caching.
4. Maven dependency caching.
5. Dockerfile optimization and build performance.
