# Docker Health Checks, Restart Policies and Graceful Shutdown

## 1. Container state versus health

  -----------------------------------------------------------------------
  State/status                        Meaning
  ----------------------------------- -----------------------------------
  Created                             Created but not started

  Running                             Main container process is running

  Healthy                             Configured health check passes

  Unhealthy                           Health check failed the configured
                                      number of consecutive times

  Exited                              Main container process stopped
  -----------------------------------------------------------------------

Running does not mean healthy. An unhealthy status means the configured
check is failing; it does not necessarily prove that the entire
application is unreachable.

## 2. HEALTHCHECK

Example Dockerfile instruction:

``` dockerfile
HEALTHCHECK \
  --interval=30s \
  --timeout=5s \
  --start-period=10s \
  --retries=3 \
  CMD wget -q -O /dev/null http://localhost:8080/ || exit 1
```

  Setting            Meaning
  ------------------ ---------------------------------------
  `--interval`       Time between checks
  `--timeout`        Maximum time allowed for a check
  `--start-period`   Startup grace period
  `--retries`        Consecutive failures before unhealthy
  `CMD`              Command executed

The executable used by the check must exist in the image. Minimal Java
images may not include `wget` or `curl`.

## 3. Nginx health-check lab

``` bash
docker run -d \
  --name nginx-health-test \
  -p 8087:80 \
  --health-cmd="wget -q -O /dev/null http://127.0.0.1/ || exit 1" \
  --health-interval=10s \
  --health-timeout=3s \
  --health-retries=3 \
  --health-start-period=5s \
  nginx:alpine
```

Wait for checks, then inspect:

``` bash
docker ps
docker inspect nginx-health-test \
  --format='{{json .State.Health}}'
curl http://localhost:8087
```

### Deliberately fail the check

This removes the default page requested by the health check:

``` bash
docker exec nginx-health-test sh -c 'rm -f /usr/share/nginx/html/index.html'
```

Wait for consecutive failures:

``` bash
docker ps
```

The container should remain running but eventually become unhealthy
because Nginx can still run while the HTTP check fails.

This is a destructive exercise for a disposable container only.

## 4. Restart policies

  -----------------------------------------------------------------------
  Policy                              Behaviour
  ----------------------------------- -----------------------------------
  `no`                                Do not automatically restart

  `on-failure`                        Restart after a non-zero exit,
                                      subject to retry configuration

  `always`                            Restart after exit, subject to
                                      Docker restart rules

  `unless-stopped`                    Restart after exit unless
                                      explicitly stopped by the user
  -----------------------------------------------------------------------

### `always` versus `unless-stopped`

Both restart after an unexpected process exit.

The important difference appears after a manual stop followed by a
Docker daemon restart: - `always`: Docker restarts the container when
the daemon restarts. - `unless-stopped`: Docker keeps it stopped if it
had been explicitly stopped.

A manually stopped container remains stopped immediately after
`docker stop` for both policies. It can be started again manually.

### Restart exercise

``` bash
docker run -d \
  --name restart-test \
  --restart=always \
  nginx:alpine
```

Inspect:

``` bash
docker inspect restart-test \
  --format='{{.HostConfig.RestartPolicy.Name}}'
```

Stop manually:

``` bash
docker stop restart-test
docker ps -a
```

Start again:

``` bash
docker start restart-test
```

Stop the Nginx master process:

``` bash
docker exec restart-test nginx -s quit
```

Then inspect:

``` bash
docker ps -a
```

Check actual state and restart count; restart timing can vary.

## 5. Health checks do not automatically restart unhealthy containers

A health check reports application health. A restart policy handles
container process termination.

A standard Docker restart policy does not automatically restart a
container just because its health status becomes unhealthy while its
main process is still running.

## 6. Graceful shutdown

Docker normally sends SIGTERM to the container's main process during
`docker stop`. It waits for the stop timeout, then sends SIGKILL if the
process has not exited.

  -----------------------------------------------------------------------
  Signal                              Meaning
  ----------------------------------- -----------------------------------
  SIGTERM                             Requests termination; application
                                      can handle it and clean up

  SIGKILL                             Forces termination; cannot be
                                      caught or handled
  -----------------------------------------------------------------------

Example:

``` bash
docker stop --time=30 my-java-container
```

### Java shutdown hook

``` java
Runtime.getRuntime().addShutdownHook(new Thread(() -> {
    System.out.println("Received shutdown signal");
    System.out.println("Closing application resources...");
}));
```

A shutdown hook does not guarantee that all in-flight work finishes. The
application must implement appropriate request draining, transaction
handling and resource cleanup.

### Graceful shutdown checklist

1.  Stop accepting new requests.
2.  Allow in-flight requests to finish within the termination window.
3.  Complete or safely roll back transactions.
4.  Close database connections.
5.  Stop messaging consumers and close connections safely.
6.  Flush logs and buffers.
7.  Release resources and exit.

For webMethods IS, MWS and UM, use the product's supported shutdown
procedures and account for in-flight transactions and messaging
recovery.

## 7. Kubernetes/OpenShift mapping

  Docker                   Kubernetes/OpenShift
  ------------------------ ----------------------------------------
  `HEALTHCHECK`            Readiness, liveness and startup probes
  Container process exit   Container restart behaviour
  Docker restart policy    Pod restart policy
  SIGTERM                  Termination signal during Pod shutdown
  Docker stop timeout      `terminationGracePeriodSeconds`

-   Readiness probe: determines whether a Pod should receive traffic.
-   Liveness probe: determines whether a container should be restarted.
-   Startup probe: gives a slow-starting application time to start
    before liveness checks take effect.

Docker's single `HEALTHCHECK` does not provide all three separate
Kubernetes probe behaviours.

## 8. Cleanup

``` bash
docker rm -f nginx-health-test restart-test
```

## 9. Key takeaways

-   Running does not mean healthy.
-   Health checks test a configured condition.
-   Unhealthy status alone does not trigger a Docker restart policy.
-   `always` and `unless-stopped` differ after a manual stop and daemon
    restart.
-   SIGTERM allows graceful cleanup; SIGKILL forces termination.
-   Applications must handle in-flight work safely.
