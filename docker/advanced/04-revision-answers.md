# Docker Session Revision -- December 14, 2026

## 1. ARG versus ENV

-   `ARG` defines a build-time variable.
-   `ENV` defines an environment variable persisted in image
    configuration and available to containers created from the image.
-   `ARG` can be overridden using `--build-arg`.
-   `ENV` can be overridden at runtime using `docker run -e`.

Neither is a secure secret store. Build arguments can also be exposed
through build metadata or history.

## 2. Multi-stage builds

Multi-stage builds separate the build environment from the final runtime
image.

-   Build stage: JDK, Maven, source code and build dependencies.
-   Runtime stage: JRE, application JAR and required runtime
    dependencies.

Benefits include excluding unnecessary build tools and files from the
final image, often reducing image size and attack surface.

## 3. Named volumes

A named volume stores data independently of a container's writable
layer.

``` bash
docker volume create postgres-data
docker run -d \
  --name postgres-test \
  -v postgres-data:/var/lib/postgresql/data \
  postgres:16-alpine
```

Removing the container does not normally remove the named volume. The
volume must be explicitly removed.

## 4. Compose service communication

Compose services are connected through a Compose network by default.
Services communicate using service names because Docker embedded DNS
resolves those names to container IP addresses.

Example database address: `db:5432`.

## 5. Non-root containers

Running as non-root follows least privilege. It reduces the privileges
available to the application and can reduce the impact of compromise.
Root inside a container is not automatically unrestricted root on the
host, but running as root can increase risk.

## 6. Secrets

Do not embed passwords or API keys in Dockerfiles, image environment
variables or image layers. Image configuration and metadata can expose
values. Build arguments and build history can also expose sensitive
information.

Use appropriate build-time secret mounts and secure runtime
secret-management mechanisms. Kubernetes/OpenShift Secrets also require
suitable access controls and encryption-at-rest configuration.

## 7. Running versus unhealthy

A container can be running while its health check fails.

-   Running: main container process is running.
-   Healthy: configured health check passes.
-   Unhealthy: configured health check has failed enough consecutive
    times.

Unhealthy does not always mean the entire application is unreachable; it
means the configured check is failing.

## 8. Health checks and restart policies

A health check reports application health. A restart policy handles
container process termination.

A standard Docker restart policy does not automatically restart a
container just because its health status becomes unhealthy while its
main process continues running.

## 9. `always` versus `unless-stopped`

Both restart after an unexpected process exit.

After an explicit manual stop followed by a Docker daemon restart: -
`always`: Docker restarts the container when the daemon restarts. -
`unless-stopped`: Docker keeps it stopped if it had been explicitly
stopped.

## 10. SIGTERM versus SIGKILL

-   SIGTERM requests termination and can be handled by the application.
-   SIGKILL forcibly terminates the process and cannot be caught or
    handled.

Docker normally sends SIGTERM during `docker stop`, waits for the stop
timeout and then sends SIGKILL if necessary.

## 11. Graceful shutdown

Graceful shutdown protects in-flight work and allows cleanup:

1.  Stop accepting new requests.
2.  Allow in-flight requests to finish.
3.  Complete or safely roll back transactions.
4.  Close database and messaging connections.
5.  Flush logs and buffers.
6.  Release resources and exit.

Closing threads alone is not sufficient to guarantee safe application
shutdown.

## 12. stdout versus stderr

-   stdout: Normal application output.
-   stderr: Errors and diagnostic output.

Docker captures these streams through its configured logging driver.

## 13. Log rotation

Configure `max-size` and `max-file` to control log-file growth and avoid
excessive disk consumption.

``` bash
--log-driver=json-file \
--log-opt max-size=5m \
--log-opt max-file=3
```

## 14. `docker logs` versus `docker stats`

-   `docker logs`: Application output and errors.
-   `docker stats`: Container resource consumption such as CPU, memory,
    network I/O and block I/O.

## 15. High CPU investigation

Useful first commands:

``` bash
docker stats java-container
docker top java-container
docker inspect java-container
docker logs --tail 100 java-container
```

For Java-specific diagnosis, use JVM metrics, thread dumps and profiling
tools.

## 16. Docker and Splunk

Docker does not automatically forward container logs to Splunk. A
logging collector, forwarder or supported integration is required to
collect stdout/stderr and send the data to Splunk.
