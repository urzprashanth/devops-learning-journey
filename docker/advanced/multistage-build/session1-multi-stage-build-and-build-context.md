# Docker Advanced – Session 1: Multi-stage Builds and Build Context

## 1. Learning objectives

Topics covered:

- Why multi-stage builds are needed.
- Difference between JDK and JRE.
- Understanding Docker multi-stage builds.
- Build stages and stage naming using `AS`.
- Using `COPY --from`.
- Building and running a multi-stage Java image.
- Comparing image sizes.
- Understanding Docker image history.
- Docker build context.
- Difference between Dockerfile location and build context.

---

## 2. Why do we need multi-stage builds?

In a traditional Dockerfile, we may use a JDK image to compile and run a Java application.

However, after compilation, the production container does not need the Java compiler.

We only need the Java runtime and compiled application.

### JDK vs JRE

| JDK | JRE |
|---|---|
| Java Development Kit | Java Runtime Environment |
| Contains Java compiler (`javac`) | Does not contain Java compiler |
| Used to compile Java applications | Used to execute Java applications |
| Contains development tools | Contains runtime components |

### Traditional single-stage approach

```dockerfile
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY HelloDocker.java .

RUN javac --add-modules jdk.httpserver HelloDocker.java

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]
```

Problem:

The final image contains the JDK and development tools, even though they are not required to run the application.

---

## 3. What is a multi-stage build?

Multi-stage builds allow us to use multiple `FROM` instructions in one Dockerfile.

Each stage can have a different purpose.

Example:

- Stage 1: Build the application using JDK.
- Stage 2: Run the application using JRE.

### Architecture

```text
STAGE 1: BUILD

JDK image
    |
    v
Java source code
    |
    v
Compile using javac
    |
    v
HelloDocker.class
    |
    | COPY --from=build
    v

STAGE 2: RUNTIME

JRE image
    |
    v
Copy compiled class
    |
    v
Run Java application
    |
    v
Final Docker image
```

### Important Dockerfile instructions

**FROM**

Defines the base image for a stage.

**AS build**

Assigns a name to the build stage.

**COPY --from=build**

Copies selected files from the named build stage into the current stage.

---

## 4. Practical implementation – First multi-stage Java build

Project location:

```text
devops-learning-journey/
└── docker/
    └── advanced/
        └── multistage-build/
            ├── HelloDocker.java
            └── Dockerfile
```

Navigate to the repository:

```bash
cd ~/devops-learning-journey
```

Create the directory:

```bash
mkdir -p docker/advanced/multistage-build
```

Navigate into it:

```bash
cd docker/advanced/multistage-build
```

### Multi-stage Dockerfile

```dockerfile
# Stage 1: Build application
FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

COPY HelloDocker.java .

RUN javac --add-modules jdk.httpserver HelloDocker.java


# Stage 2: Runtime application
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/HelloDocker.class .

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]
```

### Explanation

| Instruction | Purpose |
|---|---|
| `FROM eclipse-temurin:21-jdk AS build` | Creates the build stage |
| `WORKDIR /app` | Sets working directory |
| `COPY HelloDocker.java .` | Copies Java source code into build stage |
| `RUN javac ...` | Compiles Java source code |
| `FROM eclipse-temurin:21-jre` | Starts a new runtime stage |
| `COPY --from=build ...` | Copies compiled class from previous stage |
| `EXPOSE 8080` | Documents intended application port |
| `CMD` | Defines default container startup command |

Important: `EXPOSE` does not publish a port. `CMD` does not execute during image building.

---

## 5. Build the multi-stage image

Command:

```bash
docker build -t java-multistage:v1 .
```

### Build output observations

The Docker build completed successfully.

Important build steps:

```text
[build 1/4] FROM eclipse-temurin:21-jdk AS build

[build 2/4] WORKDIR /app

[build 3/4] COPY HelloDocker.java .

[build 4/4] RUN javac --add-modules jdk.httpserver HelloDocker.java

[stage-1 1/3] FROM eclipse-temurin:21-jre

[stage-1 2/3] WORKDIR /app

[stage-1 3/3] COPY --from=build /app/HelloDocker.class .
```

The final image was successfully created:

```text
java-multistage:v1
```

---

## 6. Image-size comparison

Actual Docker Desktop results:

| Image | Content size | Disk usage |
|---|---:|---:|
| my-java-app:v1 | 222 MB | 747 MB |
| my-java-app:v2 | 222 MB | 747 MB |
| java-multistage:v1 | 114 MB | 476 MB |

### Calculate size reduction

Original content size: 222 MB

Multi-stage content size: 114 MB

Reduction:

```text
222 - 114 = 108 MB
```

Percentage reduction:

```text
(108 / 222) × 100 = 48.65%
```

Result:

**48.65% reduction in image content size.**

Note: Docker Desktop disk usage and content size are different measurements. Shared layers and storage accounting affect disk usage.

### Why is the multi-stage image smaller?

The original image uses JDK.

The multi-stage image uses JRE for the final runtime.

The final image does not include the JDK compiler and the Java source code.

---

## 7. Run the multi-stage container

Command:

```bash
docker run -d \
  --name java-multistage-test \
  -p 8082:8080 \
  java-multistage:v1
```

Check container:

```bash
docker ps
```

Observed port mapping:

```text
0.0.0.0:8082->8080/tcp
```

Test application:

```bash
curl -i http://localhost:8082
```

Actual response:

```text
HTTP/1.1 200 OK

Java Docker v3 - Deployment Successful!
```

This confirms that the Java application is responding successfully.

---

## 8. Verify JRE is available but JDK compiler is absent

Check Java version:

```bash
docker exec java-multistage-test java -version
```

Actual result:

```text
openjdk version "21.0.13.1"
OpenJDK Runtime Environment Temurin-21.0.13.1+2
```

Check Java compiler:

```bash
docker exec java-multistage-test javac -version
```

Actual result:

```text
exec: "javac": executable file not found in $PATH
```

This is the expected result.

The final image contains the Java runtime but not the Java compiler.

This proves that the multi-stage build successfully separated build-time and runtime dependencies.

---

## 9. Understanding Docker image history

Command:

```bash
docker history java-multistage:v1
```

Important output:

```text
CMD ["java" "--add-modules" "jdk.httpserver" "HelloDocker"]

EXPOSE [8080/tcp]

COPY /app/HelloDocker.class .

WORKDIR /app
```

The history also shows the runtime base image layers.

The JDK compilation stage does not appear as part of the final image's filesystem history.

Important concept:

Docker executes the build stage, but only the final stage is exported as the resulting image.

---

## 10. Docker build context

Command:

```bash
docker build -t my-java-app:v1 .
```

The final `.` represents the current directory as the **Docker build context**.

### Understand each part

| Part | Meaning |
|---|---|
| `docker build` | Build a Docker image |
| `-t` | Assign image name and tag |
| `my-java-app:v1` | Image name and version |
| `.` | Current directory as build context |

### Example project structure

```text
my-project/
├── Dockerfile
├── src/
│   └── Hello.java
└── config/
    └── app.properties
```

When we execute:

```bash
docker build -t test:v1 .
```

Docker uses `my-project/` as the build context.

The files are made available to the build process, subject to `.dockerignore`.

However, Docker does not automatically copy every file into the image.

Files must be referenced through Dockerfile instructions such as:

```dockerfile
COPY src/Hello.java .
COPY config/app.properties .
```

### Important distinction

- Dockerfile tells Docker what instructions to execute.
- Build context determines which local files are available to the build.
- COPY selects files from the build context and copies them into the image.

### Dockerfile location vs build context

These are two separate concepts.

Example:

```bash
docker build -t my-java-app:v1 \
  -f docker/advanced/multistage-build/Dockerfile .
```

Here:

- `-f` specifies the Dockerfile location.
- Final `.` specifies the build context (repository root).

The Dockerfile and build context do not have to be the same directory.

### .dockerignore

A `.dockerignore` file excludes unnecessary files from the build context.

Example:

```text
.git
.DS_Store
*.log
target/
node_modules/
```

This helps reduce unnecessary build-context transfer and prevents unwanted files from being available to the build.

---

## 11. Interview questions and answers

### Q1. What is a multi-stage Docker build?

A multi-stage build uses multiple FROM instructions in a Dockerfile to separate build-time dependencies from runtime dependencies.

### Q2. Why use JDK in the build stage and JRE in the runtime stage?

JDK provides the Java compiler to convert source code into bytecode. JRE provides the runtime needed to execute the compiled application.

### Q3. What does AS build do?

It assigns a name to a build stage so that subsequent stages can refer to it.

### Q4. What does COPY --from=build do?

It copies selected files from a previous build stage into the current stage.

### Q5. Does Docker include all build-stage files in the final image?

No. Only files and layers required by the final stage are included in the resulting image.

### Q6. What is the advantage of multi-stage builds?

They help reduce final image size, remove unnecessary build tools and reduce the final image's attack surface.

### Q7. What is Docker build context?

Build context is the set of files made available to the Docker build process.

### Q8. Does the final dot represent Dockerfile location?

Not necessarily. It represents the build context. By default, Docker looks for a Dockerfile named Dockerfile in that context directory.

### Q9. Can Dockerfile location and build context be different?

Yes. Use `-f` to specify the Dockerfile separately from the build context.

### Q10. Does COPY automatically copy everything from the build context?

No. COPY transfers only the specified files or directories.

---

## 12. Revision checklist

- [x] Understand JDK vs JRE.
- [x] Understand why multi-stage builds are needed.
- [x] Understand multiple FROM instructions.
- [x] Understand AS build.
- [x] Understand COPY --from.
- [x] Create a Java multi-stage Dockerfile.
- [x] Build the multi-stage image.
- [x] Run the Java container.
- [x] Verify HTTP response.
- [x] Verify Java runtime.
- [x] Verify javac is absent.
- [x] Compare image sizes.
- [x] Understand Docker image history.
- [x] Understand Docker build context.
- [x] Understand Dockerfile location vs build context.

---

## 13. Key takeaways

1. Multi-stage builds separate compilation from runtime.
2. JDK is used to compile Java source code.
3. JRE is used to run the compiled Java application.
4. COPY --from transfers files from a previous build stage.
5. Only the final stage becomes the final image.
6. Multi-stage builds can reduce image size significantly.
7. Build context and Dockerfile location are separate concepts.
8. Docker does not automatically copy all build-context files into an image.
9. .dockerignore helps exclude unnecessary files.
10. A running container does not automatically mean the application is healthy.

---

## 14. Next session

Docker Advanced – Multi-stage Builds with Maven and JAR files.

Planned topics:

- Maven build stage
- JDK and Maven builder image
- Building executable JAR files
- Copying JAR files into runtime image
- Running a Java application from a JAR
- Build arguments (ARG) vs environment variables (ENV)
- Docker layer caching and optimization