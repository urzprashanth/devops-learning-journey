# Docker Level 3 – Session 7: Production Network Architecture and Network Segmentation

## 1. Objective

Learn how to design Docker networks for production-style applications using network segmentation.

Topics covered:
- Docker network inspection
- Frontend and backend network separation
- Connecting one container to multiple networks
- Container-to-container communication
- Network isolation
- DNS resolution troubleshooting
- Production architecture and security concepts
- Kubernetes and OpenShift networking comparison

---

## 2. Existing Docker Compose Network

Before starting the exercise, all three services were connected to the same Compose network:

Network name: `docker-compose-networking-lab_default`

Subnet: `172.19.0.0/16`

Gateway: `172.19.0.1`

### Original container IP addresses

| Container | IP address |
|---|---|
| PostgreSQL (db) | 172.19.0.2 |
| Toolbox | 172.19.0.3 |
| Java application (app) | 172.19.0.4 |

Command used:

```bash
docker network inspect docker-compose-networking-lab_default
```

### Observation

All three containers shared the same network.

Therefore, they could communicate with one another using Docker's embedded DNS and container/service names.

---

## 3. Production Network Architecture

A typical three-tier application contains:

1. Frontend
2. API / Backend
3. Database

Instead of connecting every container to one network, we can separate frontend and backend communication.

### Target architecture

```text
                FRONTEND NETWORK
                   frontend-net
                 172.20.0.0/16

                 +-------------+
                 |  Frontend   |
                 | 172.20.0.3  |
                 +-------------+
                        |
                        |
                 +-------------+
                 | Java App    |
                 | 172.20.0.2 |
                 +-------------+
                        |
                        |
                 BACKEND NETWORK
                   backend-net
                 172.21.0.0/16
                        |
                 +-------------+
                 | Java App    |
                 | 172.21.0.2 |
                 +-------------+
                        |
                 +-------------+
                 | PostgreSQL  |
                 | 172.21.0.3 |
                 +-------------+
```

The Java application is connected to both networks.

The frontend is connected only to frontend-net.

PostgreSQL is connected only to backend-net.

### Why network segmentation?

Network segmentation reduces unnecessary communication between application components.

For example:
- Frontend can communicate with the Java application.
- Java application can communicate with PostgreSQL.
- Frontend does not have a direct network connection to PostgreSQL.

This follows the principle of limiting network access to what each service requires.

---

## 4. Create Docker Networks

Create frontend network:

```bash
docker network create frontend-net
```

Create backend network:

```bash
docker network create backend-net
```

Verify:

```bash
docker network ls
```

### Network configuration

| Network | Subnet | Gateway |
|---|---|---|
| frontend-net | 172.20.0.0/16 | 172.20.0.1 |
| backend-net | 172.21.0.0/16 | 172.21.0.1 |

Docker automatically allocated these subnets in this lab.

---

## 5. Connect Containers to Multiple Networks

### Connect Java application to frontend network

```bash
docker network connect frontend-net docker-compose-networking-lab-app-1
```

### Connect Java application to backend network

```bash
docker network connect backend-net docker-compose-networking-lab-app-1
```

### Connect PostgreSQL to backend network

```bash
docker network connect backend-net docker-compose-networking-lab-db-1
```

### Create frontend test container

```bash
docker run -dit \
  --name frontend-test \
  --network frontend-net \
  alpine:3.21 sh
```

### Resulting network membership

| Container | frontend-net | backend-net |
|---|---|---|
| frontend-test | Yes | No |
| Java application | Yes | Yes |
| PostgreSQL | No | Yes |

Important concept:

A Docker container can connect to multiple networks simultaneously.

Docker assigns a separate network endpoint and IP address for each connected network.

---

## 6. Actual Network Inspection Results

Command:

```bash
docker network inspect frontend-net
```

Actual results:

| Container | IP address |
|---|---|
| Java application | 172.20.0.2 |
| frontend-test | 172.20.0.3 |

Command:

```bash
docker network inspect backend-net
```

Actual results:

| Container | IP address |
|---|---|
| Java application | 172.21.0.2 |
| PostgreSQL | 172.21.0.3 |

### Important observation

The Java application has two IP addresses:

- 172.20.0.2 on frontend-net
- 172.21.0.2 on backend-net

This happens because the container is connected to two different Docker networks.

Do not assume a container has only one IP address.

---

## 7. Test Frontend-to-Application Communication

Command:

```bash
docker exec frontend-test ping -c 4 docker-compose-networking-lab-app-1
```

Actual result:

```text
PING docker-compose-networking-lab-app-1 (172.20.0.2)

4 packets transmitted,
4 packets received,
0% packet loss
```

DNS test:

```bash
docker exec frontend-test nslookup docker-compose-networking-lab-app-1
```

Actual result:

```text
Server: 127.0.0.11

Name: docker-compose-networking-lab-app-1
Address: 172.20.0.2
```

### Explanation

The frontend and Java application share frontend-net.

Docker's embedded DNS resolves the application container name to its IP address.

Communication succeeds.

---

## 8. Test Frontend-to-Database Isolation

Command:

```bash
docker exec frontend-test nslookup docker-compose-networking-lab-db-1
```

Actual result:

```text
Server: 127.0.0.11

server can't find docker-compose-networking-lab-db-1: NXDOMAIN
```

### Why did this happen?

The PostgreSQL container is not connected to frontend-net.

Therefore, the frontend container cannot resolve its database container name through that network's Docker DNS.

Important:

NXDOMAIN is a DNS resolution failure. It is not the same as a TCP connection refusal.

### Result

Frontend cannot directly communicate with PostgreSQL through the frontend network.

---

## 9. Test Java Application-to-Database Communication

The Java application and PostgreSQL share backend-net.

Expected communication:

```text
Java application
      |
      | backend-net
      |
PostgreSQL
```

Expected PostgreSQL address on backend-net:

```text
172.21.0.3
```

The Java application image did not contain the following diagnostic commands:

```bash
ping
nslookup
```

Attempting to execute them produced:

```text
exec: "ping": executable file not found in $PATH
```

This is not evidence of a network failure.

It means the diagnostic executable is not installed in the application image.

### Use a toolbox container instead

The toolbox container already had networking utilities.

Connect it to backend-net:

```bash
docker network connect backend-net docker-compose-networking-lab-toolbox-1
```

Test DNS:

```bash
docker exec docker-compose-networking-lab-toolbox-1 nslookup docker-compose-networking-lab-db-1
```

Expected IP:

```text
172.21.0.3
```

Test TCP connectivity:

```bash
docker exec docker-compose-networking-lab-toolbox-1 nc -zv docker-compose-networking-lab-db-1 5432
```

Expected:

```text
...:5432 open
```

The toolbox was temporarily connected to multiple networks to perform diagnostics.

In production, diagnostic containers should receive only the network access they require.

---

## 10. Docker Embedded DNS

Docker provides an embedded DNS resolver for containers on user-defined networks.

Inside the container, the resolver commonly appears as:

```text
127.0.0.11
```

Check DNS:

```bash
nslookup db
```

Example result:

```text
Server: 127.0.0.11

Name: db
Address: 172.19.0.2
```

### Why use container/service names instead of IP addresses?

Container IP addresses can change when containers are recreated.

Service names provide a more stable way for applications to locate other services.

Example PostgreSQL connection hostname:

```text
db
```

Instead of hardcoding:

```text
172.19.0.2
```

---

## 11. Important Troubleshooting Concepts

| Error / Result | Meaning |
|---|---|
| NXDOMAIN | DNS cannot resolve the hostname |
| Connection refused | Host resolves, but no service accepts the connection on that port |
| Connection timed out | Connection attempt did not receive a response within the timeout |
| Connection successful | TCP connection was established |
| Executable not found | Required diagnostic command is missing inside the container |

### Recommended troubleshooting sequence

```text
1. Check container status
          |
          v
2. Check network membership
          |
          v
3. Check DNS resolution
          |
          v
4. Check destination IP
          |
          v
5. Check TCP port
          |
          v
6. Check application response
```

Useful commands:

```bash
docker ps
docker network ls
docker network inspect NETWORK_NAME
docker inspect CONTAINER_NAME
docker logs CONTAINER_NAME
docker exec CONTAINER_NAME COMMAND
```

For DNS:

```bash
nslookup HOSTNAME
```

For TCP connectivity:

```bash
nc -zv HOSTNAME PORT
```

For HTTP testing:

```bash
curl -i http://HOSTNAME:PORT
```

---

## 12. Docker Network Segmentation vs Kubernetes and OpenShift

These technologies provide related networking concepts, but they are not identical.

| Docker | Kubernetes / OpenShift |
|---|---|
| Docker bridge network | Pod networking |
| Docker embedded DNS | Kubernetes DNS / CoreDNS |
| Container network membership | Pod network connectivity |
| Docker network segmentation | NetworkPolicy-based traffic control |
| Container port | Container port in Pod specification |
| Published host port | Service / Ingress / Route exposure concepts |

### Important difference

Docker bridge networks control which containers share a network.

Kubernetes NetworkPolicy can define explicit ingress and egress rules for Pods, provided the cluster networking implementation supports and enforces those policies.

OpenShift also supports network policies.

Do not assume that simply separating Docker networks is equivalent to implementing a complete Kubernetes NetworkPolicy.

---

## 13. WebMethods Architecture Mapping

Consider a typical integration architecture:

```text
External API Consumer
        |
        v
    API Gateway
        |
        v
 Integration Server
        |
        v
    Oracle DB
```

Possible network segmentation:

- External-facing network for API traffic.
- Internal application network for Integration Server communication.
- Backend network for database communication.

The same principle applies: components should have only the network access they need.

Actual implementation depends on the infrastructure and security architecture.

---

## 14. Cleanup Commands

Remove temporary frontend container:

```bash
docker rm -f frontend-test
```

Disconnect Java application from temporary networks:

```bash
docker network disconnect frontend-net docker-compose-networking-lab-app-1

docker network disconnect backend-net docker-compose-networking-lab-app-1
```

Disconnect PostgreSQL and toolbox:

```bash
docker network disconnect backend-net docker-compose-networking-lab-db-1

docker network disconnect backend-net docker-compose-networking-lab-toolbox-1
```

Remove temporary networks:

```bash
docker network rm frontend-net backend-net
```

Verify:

```bash
docker network ls
docker compose ps
```

Expected final state:

- Original Compose network retained.
- Java application running.
- PostgreSQL running and healthy.
- Toolbox running.
- Temporary frontend and backend networks removed.
- Temporary frontend container removed.

---

## 15. Interview Questions and Answers

### Q1. What is Docker network segmentation?

Network segmentation means separating application components into different networks to limit unnecessary communication and reduce the attack surface.

### Q2. Can a Docker container belong to multiple networks?

Yes. A container can connect to multiple networks and receive a separate IP address on each network.

### Q3. Why did we connect the Java application to both frontend-net and backend-net?

Because it needs to communicate with the frontend on one network and PostgreSQL on another.

### Q4. Why couldn't the frontend resolve the PostgreSQL container name?

Because PostgreSQL was not connected to the frontend network.

### Q5. What is Docker embedded DNS?

It is Docker's internal DNS service that resolves container and service names to IP addresses on user-defined networks.

### Q6. What does NXDOMAIN mean?

It means the requested hostname does not exist in the DNS namespace being queried.

### Q7. Does network segmentation provide complete security?

No. It is one layer of security. Authentication, authorization, firewall controls, secrets management and application security are also required.

### Q8. What is the difference between Docker bridge networking and Kubernetes NetworkPolicy?

Docker bridge networks provide network membership and connectivity boundaries. Kubernetes NetworkPolicy defines explicit Pod ingress and egress traffic rules, subject to network plugin enforcement.

### Q9. Why should we avoid hardcoding container IP addresses?

Container IP addresses may change when containers are recreated. Service names provide more stable discovery.

### Q10. Why might ping fail inside an application container?

The container image might not include the ping executable. Use an approved diagnostic container or install appropriate tools in a dedicated troubleshooting image.

---

## 16. Session Completion Checklist

- [x] Inspected the original Compose network.
- [x] Created frontend-net.
- [x] Created backend-net.
- [x] Connected the Java application to both networks.
- [x] Connected PostgreSQL to backend-net.
- [x] Created frontend-test container.
- [x] Verified frontend-to-application communication.
- [x] Verified frontend could not resolve PostgreSQL.
- [x] Used toolbox for network diagnostics.
- [x] Learned production network segmentation.
- [x] Discussed Kubernetes and OpenShift networking.
- [ ] Verify temporary resources have been cleaned up.

---

## 17. Key Takeaways

1. A container can belong to multiple Docker networks.
2. Docker assigns separate IP addresses for each network endpoint.
3. Containers on a shared user-defined network can resolve one another by name.
4. Network segmentation limits unnecessary direct communication.
5. DNS failure and TCP connection refusal are different problems.
6. Diagnostic tools are not guaranteed to exist in application images.
7. Production networking requires additional security controls beyond network membership.

**Next session:** Docker networking revision and production troubleshooting, followed by the next Docker learning topic.