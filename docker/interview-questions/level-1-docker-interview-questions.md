Section 1 – Docker fundamentals
Q1. What is Docker?

Interview answer:

Docker is a containerization platform used to package applications along with their dependencies into containers. It helps applications run consistently across different environments without depending heavily on the underlying host configuration.

webMethods mapping: We can package an Integration Server runtime and required packages into a container image instead of installing everything directly on a VM.

Q2. What is containerization?

Containerization is the process of packaging an application and its dependencies into an isolated environment called a container.

Unlike traditional VM-based deployment, containers share the host operating system kernel, making them generally lighter than virtual machines.

webMethods mapping: Instead of maintaining separate manually configured VM installations for IS, we can deploy supported IS container images.

Q3. What is the difference between a Docker image and a container?
Docker image	Docker container
Blueprint of application	Running or stopped instance
Read-only image layers	Image plus writable layer
Used to create containers	Executes the application
Can create multiple containers	Created from an image

Example:
docker build -t my-java-app:v1 .    (Creates an image).

docker run -d my-java-app:v1       (Creates and starts a container).

webMethods mapping: One IS image can be used to create multiple IS container instances, provided the configuration supports that deployment model.

Q4. What is the difference between Docker and a Virtual Machine?
Docker container	Virtual machine
Shares host OS kernel	Runs its own guest OS
Generally lightweight	Generally heavier
Starts quickly	Usually takes longer
Container-level isolation	Hardware virtualization
Shares underlying kernel	Separate OS kernel

Interview tip: Docker containers are not miniature virtual machines.

Q5. What is Docker Engine?

Docker Engine is the technology responsible for building and running containers. It includes the Docker daemon, APIs and CLI components.

When you execute:
docker ps


The Docker CLI communicates with the Docker Engine to retrieve running container information.

Q6. What happens internally when you execute docker run?

For a normal image-based run:
1. Docker checks whether the image exists locally.
2. If unavailable, it attempts to pull it from a registry.
3. Docker creates a container from the image.
4. It configures the filesystem, networking and requested settings.
5. It starts the container's configured process.
Example:
docker run -d -p 8080:8080 my-java-app:v1



Section 2 – Dockerfile
Q7. What is a Dockerfile?

A Dockerfile is a text file containing instructions used to build a Docker image.

Example:
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY src/HelloDocker.java .
RUN javac --add-modules jdk.httpserver HelloDocker.java
EXPOSE 8080
CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]


webMethods mapping: A webMethods container image can be prepared using vendor-supported containerization tooling and configuration rather than manually installing the runtime each time.

Q8. Explain the FROM instruction.

FROM specifies the base image used to build a Docker image.
FROM eclipse-temurin:21-jdk


Here, we're using an Eclipse Temurin Java 21 JDK image.

Q9. What is WORKDIR?

WORKDIR sets the working directory inside the image.
WORKDIR /app


Subsequent relative paths in instructions such as COPY and RUN are resolved relative to this directory.

Q10. Explain COPY.

COPY copies files or directories from the build context into the image filesystem.
COPY src/HelloDocker.java .


Here:
- Source: src/HelloDocker.java
- Destination: current working directory (/app).
Q11. What is RUN?

RUN executes commands during image building.
RUN javac --add-modules jdk.httpserver HelloDocker.java


This compiles our Java application while building the image.

Q12. Difference between RUN and CMD?

This is a very common interview question.
RUN	CMD
Executes during image build	Executes when container starts
Creates image layers	Defines default container command
Can appear multiple times	Only the last CMD instruction takes effect

Q13. What is CMD?

CMD specifies the default command executed when a container starts.
CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]


Q14. What is ENTRYPOINT?

ENTRYPOINT defines the primary executable of a container.

For example:
ENTRYPOINT ["java"]
CMD ["-version"]


Here, CMD provides default arguments to ENTRYPOINT.

Q15. Difference between CMD and ENTRYPOINT?
- CMD provides a default command or arguments that can be overridden.
- ENTRYPOINT defines the primary executable and is generally retained when command arguments are supplied at runtime.

Q16. What is EXPOSE?
EXPOSE 8080


It documents the port on which the application listens inside the container.

Important: EXPOSE does not publish the port to your Mac. You need -p or an equivalent networking configuration to make it accessible from outside the container.

Q17. What is the difference between COPY and ADD?
COPY	ADD
Copies files/directories	Copies files/directories
Straightforward behaviour	Additional capabilities, including local tar extraction
Preferred for normal copying	Use when its additional features are needed

Interview tip: Prefer COPY when you simply need to copy application files.

Q18. What is .dockerignore?

.dockerignore specifies files and directories that should be excluded from the Docker build context.

Example:
.git
.DS_Store
*.log
target/


This prevents unnecessary files from being sent to the Docker builder.

webMethods mapping: We should avoid including temporary files, local environment settings and unnecessary installation artifacts in container build contexts.

Section 3 – Docker images and containers
Q19. How do you build a Docker image?
docker build -t my-java-app:v1 .


- -t: Assign image name and tag.
- .: Current directory is the build context.
Q20. Where are Docker images stored on your Mac?

Docker Desktop manages image storage inside its Linux VM.

You can list images using:
docker images


To export an image:
docker save -o my-java-app.tar my-java-app:v1


Q21. What are Docker image layers?

Docker images consist of layers created by build instructions.

For example:
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY src/HelloDocker.java .
RUN javac --add-modules jdk.httpserver HelloDocker.java


These instructions contribute to the image's build history and filesystem layers. Some instructions, such as WORKDIR, may produce filesystem changes, while others may be metadata-only.

Layers can be reused between image builds, helping reduce build time and storage usage.

Q22. What is Docker layer caching?

Docker can reuse previously built layers when the corresponding instructions and their dependencies haven't changed.

For example, if only your Java source code changes, Docker may reuse the base image and earlier unchanged layers while rebuilding the affected layers.

Q23. How do you list all containers?
docker ps


Shows running containers.
docker ps -a


Shows all containers, including stopped ones.

Q24. How do you view container logs?
docker logs java-container


For continuous log monitoring:
docker logs -f java-container


webMethods mapping: Similar troubleshooting mindset to checking Integration Server logs and UM logs when a service or realm fails to start.

Q25. How do you enter a running container?
docker exec -it java-container sh


This opens an interactive shell inside the container, provided a shell is available in its image.

Q26. What happens when you delete a container?

The container is removed along with its writable filesystem layer. The underlying image and independently managed volumes are not automatically removed.

Q27. Can multiple containers run from the same image?

Yes.
docker run -d --name app1 my-java-app:v1
docker run -d --name app2 my-java-app:v1


Both containers use the same image but have separate writable container layers.

Section 4 – Docker Compose
Q28. What is Docker Compose?

Docker Compose is a tool used to define and manage multi-container applications using a YAML configuration file.

It allows you to define application services, images, networks, volumes and other settings in one place.

Q29. Why do we use Docker Compose?

Instead of manually executing multiple Docker commands, we define the application environment in a YAML file and manage it using Compose commands.

For example:
docker compose up -d --build


Q30. Difference between Docker and Docker Compose?

Docker CLI allows us to perform individual container operations.

Docker Compose allows us to define and manage an application consisting of one or more services.

Q31. What is the difference between docker compose up and docker compose up --build?
- docker compose up: Builds an image if required and starts the services. It does not force a rebuild of an existing image.
- docker compose up --build: Requests an image build before starting services.
Q32. What is the difference between docker compose stop and docker compose down?
stop	down
Stops containers	Stops and removes containers
Keeps containers	Removes containers
Can restart using start	Can recreate using up
Keeps networks	Removes Compose-created networks

Q33. What happens to Docker images when you execute docker compose down?

Normally, images remain.

To remove images as well:
docker compose down --rmi all


To remove named volumes too:
docker compose down -v


Be careful with volume deletion because persistent data may be lost.

Section 5 – Troubleshooting and practical scenarios
These are especially important for DevOps interviews.

Q34. You executed docker run -d, received a container ID, but the container is not showing in docker ps. What will you do?

Interview answer:

First, I would check all containers using docker ps -a to identify whether the container exited.

Then I would check its logs using docker logs <container-name>.

I would also inspect its exit code and state using docker inspect.

Based on the error, I would troubleshoot the application startup command, missing dependencies, configuration or port conflicts.

Your actual experience: This is exactly what happened when our Java container failed because of the incorrect --add--modules option.

Q35. Your Java code changed, but the old response is still appearing in the browser. What could be wrong?

Interview answer:

I would first verify that the source code was updated and saved. Then I would rebuild the image and recreate the container using the new image.

I would also verify the image tag and ensure the container is running the expected image.

Example:
docker compose up -d --build


A running container does not automatically receive changes made to the source code on the host.

7. Important webMethods scenario-based questions
Let's take your actual infrastructure and extend the interview preparation.

Q36. How would you containerize Integration Server?

I would first identify the IS version, required fixes, installed packages and external dependencies. Then I would use the vendor-supported containerization tooling to prepare the IS image, externalize environment-specific configurations, build and push the image to a registry, and deploy it on the target orchestration platform.

Q37. How would you handle IS-to-UM communication when both are running in separate containers?

I would configure the appropriate network connectivity and service endpoints. In Docker Compose, I could use service-name-based DNS communication. In Kubernetes/OpenShift, I would use Kubernetes Services and the appropriate DNS endpoints.

I would also validate ports, firewall rules, TLS configuration and UM realm connectivity.

Q38. What happens if an IS container crashes?

The orchestration platform should detect the container failure and restart or recreate it according to the workload configuration and restart policy.

However, I would also investigate the root cause through application logs, JVM logs, resource utilization and container events rather than relying only on automatic restarts.

Q39. How would you scale Integration Server containers?

I would first validate that the IS deployment is designed for horizontal scaling, including session handling, shared dependencies, package configuration and workload distribution.

Then I could increase replicas using the orchestration platform.

Q40. Can we containerize UM in the same way as a simple Java application?

Not operationally. Although both can be packaged as container images, UM requires additional considerations such as persistent messaging data, realm identity, cluster configuration, storage, recovery and supported networking.
