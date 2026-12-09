# Docker Level 3 – Networking
## Sessions 4, 5 & 6: Port Publishing, Compose Networking and Troubleshooting

---

# Session 4 – Port Publishing and Host-to-Container Communication

## 1. Host Port vs Container Port

Docker containers run in isolated network environments.

An application inside a container may listen on port `8080`, while we expose it to the host using port `8081`.

Docker command:

```bash
docker run -d --name java-port-test -p 8081:8080 my-java-app:v1
```

Syntax:

```text
-p HOST_PORT:CONTAINER_PORT
```

In this example:

- Host port = 8081
- Container port = 8080

Access the application from Mac:

```bash
curl http://localhost:8081
```

Expected response:

```text
Hello from Java Docker Container!
```

## 2. Understanding Port Mapping

```text
Mac Host
  |
  | localhost:8081
  |
  v
Docker Port Publishing
  |
  | 8081 → 8080
  |
  v
Java Container
  |
  | Application listens on 8080
  |
  v
Java Application
```

The host port and container port do not need to be the same.

Examples:

```bash
docker run -d -p 8081:8080 my-java-app:v1

docker run -d -p 9090:8080 my-java-app:v1

docker run -d -p 7070:8080 my-java-app:v1
```

All three examples publish the application's internal port 8080 using different host ports.

## 3. Multiple Containers Using the Same Internal Port

Two containers can listen on the same internal port.

Example:

```bash
docker run -d --name java-a -p 8081:8080 my-java-app:v1

docker run -d --name java-b -p 8082:8080 my-java-app:v1
```

Both containers listen internally on 8080.

But the host accesses them using different ports:

```bash
curl http://localhost:8081

curl http://localhost:8082
```

Why does this work?

Each container has its own network namespace and can use the same internal port.

However, two containers cannot simultaneously bind the same host IP and port combination.

## 4. Port Conflict

Example:

```bash
docker run -d --name java-c -p 8081:8080 my-java-app:v1
```

If another container already occupies host port 8081, Docker returns an error similar to:

```text
Bind for 0.0.0.0:8081 failed: port is already allocated
```

This is a host port conflict.

Check running containers:

```bash
docker ps
```

Check all containers:

```bash
docker ps -a
```

Remove a failed container if necessary:

```bash
docker rm java-c
```

## 5. Useful Port Commands

List published ports:

```bash
docker ps
```

Inspect port mapping:

```bash
docker port java-a
```

Example output:

```text
8080/tcp -> 0.0.0.0:8081
8080/tcp -> [::]:8081
```

This indicates that container port 8080 is published on host port 8081 for IPv4 and IPv6.

Test HTTP connectivity:

```bash
curl http://localhost:8081
```

Check whether a host port is listening on macOS:

```bash
lsof -nP -iTCP:8081 -sTCP:LISTEN
```

Note: Docker Desktop on macOS handles port forwarding through its Linux VM and networking components. The process shown by lsof may be Docker Desktop rather than the Java process.

## 6. EXPOSE vs -p

Dockerfile:

```dockerfile
EXPOSE 8080
```

EXPOSE:
- Documents the intended container port.
- Does not publish the port to the host.
- Does not create host port forwarding.

Port publishing:

```bash
docker run -p 8081:8080 my-java-app:v1
```

This publishes the container port to the host.

Another option:

```bash
docker run -P my-java-app:v1
```

`-P` publishes exposed ports using automatically assigned host ports.

## 7. Application Binding: 127.0.0.1 vs 0.0.0.0

Inside a container:

`127.0.0.1` means the application's loopback interface inside that container.

`0.0.0.0` means the application listens on all IPv4 interfaces inside the container.

For an application that needs to be accessed through the container's network interface, it generally needs to listen on `0.0.0.0`.

Our Java application uses:

```java
HttpServer server =
    HttpServer.create(new InetSocketAddress(8080), 0);
```

This constructor binds to the wildcard address.

Important: `0.0.0.0` here refers to interfaces inside the container, not every network interface on the internet.

## 8. Docker Port Publishing Interview Questions

**Q1. What is port mapping in Docker?**

Port mapping publishes a container port to a host port so applications outside the container can access it.

**Q2. Explain -p 8081:8080.**

It maps host port 8081 to container port 8080.

**Q3. Can two containers use the same internal port?**

Yes. Each container has its own network namespace. They can use different host ports for publishing.

**Q4. Why does Docker show port already allocated?**

Another process or container is already using the requested host IP and port combination.

**Q5. Does EXPOSE publish a port?**

No. EXPOSE documents the intended container port. Use `-p` or `-P` to publish ports.

**Q6. What is the difference between 127.0.0.1 and 0.0.0.0 inside a container?**

127.0.0.1 refers to the container's loopback interface. 0.0.0.0 listens on all IPv4 interfaces inside the container.

---

# Session 5 – Docker Compose Networking

## 1. What is Docker Compose Networking?

Docker Compose automatically creates a project-specific default network when starting services.

Containers connected to this network can communicate using their service names.

Example:

```yaml
services:
  app:
    image: my-java-app:v1

  db:
    image: postgres:16-alpine
```

The Java application can communicate with PostgreSQL using:

```text
db:5432
```

Here:

- `db` = Compose service name.
- `5432` = PostgreSQL internal port.
- Docker embedded DNS resolves the service name to the database container's IP address.

We do not need to hardcode container IP addresses.

## 2. Important Compose Networking Concepts

1. Compose creates a default network automatically.
2. Services on the same network can communicate.
3. Service names are used for DNS-based discovery.
4. Container IP addresses can change when containers are recreated.
5. Service names provide stable discovery within the Compose project.
6. Host port publishing is not required for container-to-container communication.

## 3. Practical Lab – Java and PostgreSQL

### Architecture

```text
Mac Host
   |
   | localhost:8081
   |
   v
Java Application Container
   |
   | app:8080
   |
   | Docker Compose Network
   |
   v
PostgreSQL Container
   |
   | db:5432
   |
   Database
```

### Compose Configuration

File: `compose.yaml`

```yaml
services:
  app:
    image: my-java-app:v1
    ports:
      - "8081:8080"
    depends_on:
      db:
        condition: service_healthy

  db:
    image: postgres:16-alpine
    environment:
      POSTGRES_USER: labuser
      POSTGRES_PASSWORD: localdev123
      POSTGRES_DB: labdb
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U labuser -d labdb"]
      interval: 5s
      timeout: 3s
      retries: 10

  toolbox:
    image: alpine:3.21
    command: ["sh", "-c", "sleep infinity"]
    depends_on:
      db:
        condition: service_healthy
```

Credentials are only for this local learning lab. Never use these credentials in production.

### Commands Practised

Start services:

```bash
docker compose up -d
```

Check service status:

```bash
docker compose ps
```

Enter toolbox:

```bash
docker compose exec toolbox sh
```

Check DNS:

```bash
nslookup db

nslookup app
```

Check PostgreSQL connectivity:

```bash
nc -zv db 5432
```

Check Java connectivity:

```bash
nc -zv app 8080
```

Test Java HTTP response:

```bash
wget -qO- http://app:8080
```

Exit toolbox:

```bash
exit
```

## 4. Actual Practical Results

Compose containers:

| Service | Status |
|---|---|
| app | Running |
| db | Running (healthy) |
| toolbox | Running |

DNS result:

```text
Server: 127.0.0.11
Address: 127.0.0.11:53

Name: db
Address: 172.19.0.2
```

Java application IP from connectivity test:

```text
172.19.0.4
```

PostgreSQL connectivity:

```text
db (172.19.0.2:5432) open
```

Java connectivity:

```text
app (172.19.0.4:8080) open
```

HTTP response:

```text
Hello from Java Docker Container!
```

All these tests succeeded.

Important: IP addresses are from this particular lab run. They should not be hardcoded because they can change.

## 5. Host Port vs Container Port vs Service Address

| Communication | Address | Host publishing required? |
|---|---|---|
| Mac to Java | localhost:8081 | Yes |
| Java to PostgreSQL | db:5432 | No |
| Toolbox to Java | app:8080 | No |
| Toolbox to PostgreSQL | db:5432 | No |

`ports:` publishes a container port to the host.

It is not required for communication between containers on the same network.

## 6. depends_on and Healthcheck

### depends_on

Controls service startup dependencies.

### healthcheck

Checks whether a service is ready according to the configured health command.

Example:

```yaml
depends_on:
  db:
    condition: service_healthy
```

This waits for the database health check to pass before starting the dependent service.

A simple `depends_on` without a health condition does not guarantee database readiness.

## 7. Docker Compose Networking Interview Questions

**Q1. How do containers communicate in Docker Compose?**

Containers on the same Compose network communicate using service names and internal ports. Docker embedded DNS resolves service names.

**Q2. Is publishing a database port mandatory for application connectivity?**

No. If the application and database are on the same Docker network, the application can communicate using the database service name and internal port.

**Q3. Why should we use service names instead of container IP addresses?**

Container IP addresses can change when containers are recreated. Service names provide stable discovery within the Compose network.

**Q4. What is Docker embedded DNS?**

It is Docker's internal DNS functionality that resolves container and service names to their network addresses on user-defined networks.

**Q5. Can one container connect to multiple Docker networks?**

Yes. A container can belong to multiple networks and communicate with containers accessible through those networks.

**Q6. What is the purpose of Docker healthcheck?**

It periodically evaluates a configured command to determine whether a container's service is healthy.

**Q7. Does depends_on guarantee application readiness?**

A basic depends_on controls startup order, not readiness. A healthcheck with service_healthy can be used to wait for a dependency to become healthy.

---

# Session 6 – Docker Networking Troubleshooting

## 1. Three Common Networking Failures

| Problem | Meaning |
|---|---|
| DNS resolution failure | Hostname cannot be resolved |
| Connection refused | Destination reached, but requested port is not accepting connections |
| Connection timeout | No response received within the connection timeout |

These errors have different causes and require different troubleshooting approaches.

## 2. DNS Resolution Failure

Example:

```bash
nslookup database
```

If the actual Compose service is named `db`, the name `database` may not resolve.

Possible causes:

- Incorrect service name.
- Container not connected to expected network.
- Incorrect network alias.
- DNS or network configuration issue.

Correct hostname in our lab:

```text
db
```

Example JDBC URL:

```properties
spring.datasource.url=jdbc:postgresql://db:5432/labdb
```

The hostname must match the actual Compose service name or a configured network alias.

## 3. Connection Refused

Example:

```bash
nc -zv db 9999
```

This should fail because PostgreSQL is not listening on port 9999.

Compare:

```bash
nc -zv db 5432
```

This should succeed when PostgreSQL is running and accepting connections.

Possible causes of connection refused:

- Service is not running.
- Application is not listening on the requested port.
- Incorrect destination port.
- Application is bound to an unsuitable interface.

## 4. Connection Timeout

A connection timeout means the connection attempt did not receive a response within the configured time.

Possible causes:

- Network routing issue.
- Firewall or packet filtering.
- Network isolation.
- Destination unavailable.
- Incorrect network configuration.

A timeout does not automatically prove that a firewall is responsible.

## 5. Network Isolation

Containers connected to different Docker networks do not automatically communicate through Docker's user-defined network DNS.

Create a network:

```bash
docker network create isolated-net
```

Create a container:

```bash
docker run -dit \
  --name isolated-test \
  --network isolated-net \
  alpine:3.21 sh
```

Inspect:

```bash
docker inspect isolated-test
```

Attempt to resolve the Compose database:

```bash
docker exec isolated-test ping -c 4 db
```

The hostname is not expected to resolve while the container is only connected to `isolated-net`.

### Fix the Problem

Connect the container to the Compose network:

```bash
docker network connect \
  docker-compose-networking-lab_default \
  isolated-test
```

Try again:

```bash
docker exec isolated-test ping -c 4 db
```

It should now resolve and communicate, assuming ICMP traffic is permitted.

Inspect network membership:

```bash
docker inspect isolated-test
```

The container should now belong to two networks:

1. isolated-net
2. docker-compose-networking-lab_default

A Docker container can be attached to multiple networks simultaneously.

Note: Confirm the actual Compose network name using `docker network ls`.

## 6. Common Troubleshooting Commands

| Command | Purpose |
|---|---|
| `docker ps` | List running containers |
| `docker ps -a` | List all containers |
| `docker compose ps` | Check Compose services |
| `docker network ls` | List Docker networks |
| `docker network inspect NETWORK` | Inspect network configuration |
| `docker inspect CONTAINER` | Inspect container configuration |
| `docker compose logs app` | View application logs |
| `docker compose logs db` | View database logs |
| `nslookup db` | Test DNS resolution |
| `nc -zv db 5432` | Test TCP connectivity |
| `ping -c 4 db` | Test ICMP connectivity |
| `docker network connect NETWORK CONTAINER` | Attach container to network |
| `docker network disconnect NETWORK CONTAINER` | Detach container from network |

Important:

- Ping success does not prove that the application TCP port is working.
- TCP connectivity success does not prove application-level authentication or functionality.
- Connection timeout does not automatically mean firewall issue.

## 7. Practical Troubleshooting Sequence

When an application cannot connect to a database:

1. Check whether both containers are running.
2. Inspect Docker network membership.
3. Check whether the database service name resolves.
4. Check whether the database port is reachable.
5. Check database and application logs.
6. Verify hostname, port, credentials and connection URL.
7. Check firewall, routing and listening-interface configuration if necessary.

Useful command sequence:

```bash
docker compose ps

docker network ls

docker network inspect NETWORK_NAME

docker compose exec toolbox sh

nslookup db

nc -zv db 5432

docker compose logs db

docker compose logs app
```

## 8. WebMethods and OpenShift Relevance

Imagine a multi-container webMethods deployment:

```text
Integration Server
       |
       | Internal network
       |
       +------ Universal Messaging
       |
       +------ Database
```

Illustrative internal service addresses:

```text
um:9000
db:1521
```

Actual ports depend on product configuration.

In OpenShift, Kubernetes Services provide stable service discovery for workloads, even when individual pod IP addresses change.

Docker Compose service-name discovery is a useful foundation for understanding this concept.

---

# Revision Checklist

## Session 4 – Port Publishing

- [ ] Explain host port vs container port.
- [ ] Explain -p HOST:CONTAINER.
- [ ] Understand why multiple containers can use the same internal port.
- [ ] Understand host port conflicts.
- [ ] Differentiate EXPOSE and -p.
- [ ] Explain 127.0.0.1 vs 0.0.0.0.

## Session 5 – Compose Networking

- [ ] Explain Docker Compose default networking.
- [ ] Explain service-name DNS resolution.
- [ ] Differentiate host ports and container ports.
- [ ] Explain why database ports do not need host publishing.
- [ ] Understand Docker embedded DNS.
- [ ] Understand depends_on and healthcheck.

## Session 6 – Troubleshooting

- [ ] Differentiate DNS failure and connection refused.
- [ ] Explain connection timeout.
- [ ] Understand Docker network isolation.
- [ ] Explain multiple network attachments.
- [ ] Practise docker network inspect.
- [ ] Practise nslookup and nc.

---

# Next Session – Practical Troubleshooting Continuation

1. Simulate DNS resolution failure.
2. Simulate connection refused.
3. Create an isolated Docker network.
4. Connect a container to multiple networks.
5. Troubleshoot container connectivity.

After that:

- Docker networking drivers in more depth.
- Bridge vs host networking.
- Production networking patterns.
- Kubernetes Services and networking foundations.

**Learning principle:** Understand why a connection works or fails instead of memorising Docker commands.
