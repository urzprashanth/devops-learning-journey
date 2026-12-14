# Docker Logging, Monitoring and Troubleshooting

## 1. Logging architecture

Container applications commonly write: - `stdout` (standard output):
normal application messages. - `stderr` (standard error): errors and
diagnostic output.

Docker captures these streams through the configured logging driver.

``` text
Application
  |-- stdout
  |-- stderr
        |
        v
Docker logging driver
        |
        v
Log collector / forwarder
        |
        v
Central platform (for example, Splunk)
```

Docker does not automatically forward logs to Splunk merely because a
container is running. A supported logging driver, collector or
forwarding mechanism must be configured.

## 2. stdout versus stderr

  Stream   Typical use
  -------- --------------------------------------------------------
  stdout   Normal output, startup messages, successful processing
  stderr   Errors, exceptions and diagnostic messages

Java example:

``` java
System.out.println("Application started successfully");
System.err.println("Database connection failed");
```

Applications should generally write container logs to stdout/stderr
rather than relying only on files in the container writable layer.

## 3. Common logging drivers

  Driver        Purpose
  ------------- -----------------------------------------------------
  `json-file`   Stores container logs in JSON files
  `local`       Local log storage with rotation-oriented management
  `journald`    Sends logs to systemd journal
  `syslog`      Sends logs to a syslog server
  `fluentd`     Sends logs to Fluentd
  `gelf`        Sends logs using Graylog Extended Log Format

Available drivers and behaviour depend on Docker Engine configuration.
Some drivers support dual logging so Docker can retain a local cache for
`docker logs`; behaviour differs by driver and configuration.

## 4. Configure log rotation

Start Nginx:

``` bash
docker run -d \
  --name logging-test \
  -p 8088:80 \
  --log-driver=json-file \
  --log-opt max-size=5m \
  --log-opt max-file=3 \
  nginx:alpine
```

-   `max-size=5m`: Rotate when a log file reaches approximately 5 MB.
-   `max-file=3`: Retain up to three log files.

Log rotation helps prevent log files from growing without bounds and
consuming excessive disk space.

## 5. Generate and inspect logs

Generate HTTP requests:

``` bash
curl http://localhost:8088
```

Repeat several times.

View logs:

``` bash
docker logs logging-test
```

Last 10 lines:

``` bash
docker logs --tail 10 logging-test
```

Logs from the last five minutes:

``` bash
docker logs --since 5m logging-test
```

Follow logs:

``` bash
docker logs -f logging-test
```

Press Ctrl+C to stop following output; this does not stop the container.

## 6. Inspect logging configuration

``` bash
docker inspect logging-test \
  --format='Driver={{.HostConfig.LogConfig.Type}}'
```

``` bash
docker inspect logging-test \
  --format='{{json .HostConfig.LogConfig.Config}}'
```

## 7. Resource monitoring

Live container resource usage:

``` bash
docker stats
```

One container:

``` bash
docker stats logging-test
```

Single snapshot:

``` bash
docker stats --no-stream
```

Metrics include CPU, memory, network I/O, block I/O and process count.

Inspect processes:

``` bash
docker top logging-test
```

Inspect configuration and state:

``` bash
docker inspect logging-test
```

Inspect recent Docker events:

``` bash
docker events --since 10m --filter container=logging-test
```

Events can include start, stop and health-status changes.

## 8. Troubleshooting workflow

1.  Check status:

    ``` bash
    docker ps -a
    ```

2.  Examine application output:

    ``` bash
    docker logs --tail 100 container-name
    ```

3.  Check resource usage:

    ``` bash
    docker stats --no-stream
    ```

4.  Check processes:

    ``` bash
    docker top container-name
    ```

5.  Inspect configuration and state:

    ``` bash
    docker inspect container-name
    ```

6.  Check lifecycle events:

    ``` bash
    docker events --since 10m
    ```

## 9. Investigating high CPU usage

Useful first commands:

``` bash
docker stats java-container
docker top java-container
docker inspect java-container
docker logs --tail 100 java-container
```

For deeper Java diagnosis, use JVM metrics, thread dumps and profiling
tools. `docker stats` does not show Java heap usage by itself.

## 10. Splunk integration

``` text
Java application container
       |
       v
stdout / stderr
       |
       v
Log collector / forwarder
       |
       v
Splunk
       |
       v
Searches, dashboards and alerts
```

A collector or forwarding integration is required. In
Kubernetes/OpenShift, a cluster-level logging collector can collect
application Pod logs and forward them to a central platform, depending
on the configured architecture.

## 11. Traditional versus container monitoring

  -----------------------------------------------------------------------
  Traditional server environment      Container environment
  ----------------------------------- -----------------------------------
  IS server log files                 Container stdout/stderr and
                                      configured application logs

  OS CPU monitoring                   Container CPU monitoring

  JVM memory monitoring               JVM and container memory monitoring

  Server process monitoring           Container process monitoring

  Splunk log forwarding               Container log collection and
                                      forwarding

  Server availability                 Container and application health
  -----------------------------------------------------------------------

## 12. Cleanup

``` bash
docker rm -f logging-test
```

## 13. Key takeaways

-   stdout is normal output; stderr is error output.
-   Logging drivers determine how container logs are handled.
-   Configure log rotation to control disk usage.
-   `docker logs` investigates application output.
-   `docker stats` monitors resource consumption.
-   `docker top` shows running processes.
-   `docker inspect` provides configuration and state.
-   `docker events` helps investigate lifecycle changes.
-   Splunk integration requires a collector or forwarding mechanism.
