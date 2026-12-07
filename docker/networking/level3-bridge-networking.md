# Docker Level 3 – Networking Fundamentals: Bridge Networks

## 1. What is Docker Networking?

Docker networking allows containers to communicate with:

- Other containers.
- The Docker host.
- External networks and the internet.

Example architecture:

```text
Docker Host
    |
    |--- Docker Network
              |
              |--- Java Application Container
              |
              |--- Database Container
              |
              |--- Redis Container
```

Docker networking provides connectivity, network isolation and service discovery.

---

## 2. Docker Network Drivers

Docker supports different network drivers.

| Driver | Purpose |
|---|---|
| Bridge | Connects containers through a virtual bridge network |
| Host | Container shares the host network namespace |
| None | Disables normal container networking |
| Overlay | Connects containers across multiple Docker hosts in supported setups |
| Macvlan | Gives containers their own MAC addresses on a physical network |

**Important:** Docker Desktop on macOS uses a Linux VM. Host networking behaviour is therefore not identical to native Linux Docker Engine.

For our learning, we are focusing primarily on bridge networking.

---

## 3. Default Bridge vs User-Defined Bridge

Docker automatically creates a default bridge network called `bridge`.

We can also create our own bridge networks.

| Feature | Default Bridge | User-Defined Bridge |
|---|---|---|
| Created automatically | Yes | No |
| Container name DNS | Not provided by default | Supported |
| Network isolation | Yes | Yes |
| Container communication | Yes, using IP addresses | Yes, using names or IP addresses |
| Recommended for application communication | No | Yes |

**Recommendation:** Use user-defined bridge networks for application containers that need to communicate with one another.

---

## 4. Docker Network Commands

### List all networks

```bash
docker network ls
```

### Inspect default bridge network

```bash
docker network inspect bridge
```

### Create a user-defined bridge network

```bash
docker network create app-network
```

### Inspect a specific network

```bash
docker network inspect app-network
```

### Remove a network

```bash
docker network rm app-network
```

### Remove unused networks

```bash
docker network prune
```

Be careful: network pruning removes unused networks.

---

## 5. Understanding Docker Network IP Addresses

When a user-defined bridge network is created, Docker allocates an IP address range and a gateway.

Our practical experiment produced:

```text
Network: app-network
Driver: bridge
Subnet: 172.19.0.0/16
Gateway: 172.19.0.1
```

Two containers received these IP addresses:

| Container | IP Address |
|---|---|
| app1 | 172.19.0.2 |
| database | 172.19.0.3 |

### Understanding CIDR /16

```text
172.19.0.0/16
```

- 32 bits in an IPv4 address.
- First 16 bits identify the network.
- Remaining 16 bits are available for host addressing.
- Total addresses = 2^16 = 65,536.
- Subnet mask = 255.255.0.0.

Docker automatically assigns container IP addresses from the configured subnet.

### Important gateway distinction

My home Wi-Fi router gateway:

```text
192.168.29.1
```

My Docker bridge network gateway:

```text
172.19.0.1
```

These are different gateways.

The Docker bridge gateway is part of Docker's network inside Docker Desktop's Linux VM. It is not my Mac's Wi-Fi router.

---

## 6. Container-to-Container Communication

### Create the first container

```bash
docker run -dit \
  --name app1 \
  --network app-network \
  alpine sh
```

### Create the second container

```bash
docker run -dit \
  --name database \
  --network app-network \
  alpine sh
```

### Verify running containers

```bash
docker ps
```

### Test communication using container name

```bash
docker exec app1 ping -c 4 database
```

### Test reverse communication

```bash
docker exec database ping -c 4 app1
```

Both containers can communicate because they belong to the same user-defined bridge network.

### Understanding Docker Embedded DNS

When we execute:

```bash
docker exec app1 ping -c 4 database
```

Docker resolves:

```text
database
```

to the container's IP address.

In our experiment:

```text
database = 172.19.0.3
```

This is Docker's embedded DNS functionality for user-defined networks.

### Why use container names instead of IP addresses?

Container IP addresses can change when containers are recreated.

Using container names provides more stable service discovery.

For example:

```text
database:5432
```

is preferable to hardcoding:

```text
172.19.0.3:5432
```

provided the database remains discoverable by that name on the shared network.

---

## 7. Docker Network Isolation

Containers connected to different user-defined bridge networks do not automatically communicate with each other.

### Create another network

```bash
docker network create isolated-net
```

### Create a container on isolated-net

```bash
docker run -dit \
  --name isolated-test \
  --network isolated-net \
  alpine sh
```

Now:

```text
app-network
    |
    |--- app1
    |
    |--- database

isolated-net
    |
    |--- isolated-test
```

Try:

```bash
docker exec app1 ping -c 2 isolated-test
```

The hostname should not resolve through `app-network` because `isolated-test` is not connected to that network.

This demonstrates Docker network isolation.

---

## 8. Connecting an Existing Container to Another Network

Docker allows an existing container to connect to multiple networks.

### Connect isolated-test to app-network

```bash
docker network connect app-network isolated-test
```

Now the container belongs to:

- isolated-net
- app-network

Verify:

```bash
docker inspect isolated-test
```

Look under the `Networks` section.

Test communication:

```bash
docker exec app1 ping -c 4 isolated-test
```

It should now resolve and communicate over the shared network.

### Disconnect a container from a network

```bash
docker network disconnect app-network isolated-test
```

The container remains connected to `isolated-net`.

**Important:** A container can have multiple network attachments and a separate IP address on each network.

---

## 9. Three-Tier Application Architecture

A common application architecture uses network segmentation.

Example:

```text
Frontend
   |
   | frontend-net
   |
Application API
   |
   | backend-net
   |
Database
```

Network membership:

| Container | Network |
|---|---|
| Frontend | frontend-net |
| Application API | frontend-net, backend-net |
| Database | backend-net |

Benefits:

- Reduces unnecessary direct connectivity.
- Separates application tiers.
- Provides better network organisation.
- Helps implement security boundaries.

Network segmentation alone is not complete security. Additional firewall, authentication and access-control mechanisms are necessary.

---

## 10. Understanding `docker run -dit`

Example:

```bash
docker run -dit \
  --name app1 \
  --network app-network \
  alpine sh
```

`-dit` combines three options.

| Option | Full Form | Purpose |
|---|---|---|
| `-d` | Detached | Runs the container in the background |
| `-i` | Interactive | Keeps standard input open |
| `-t` | TTY | Allocates a pseudo-terminal |

### -d – Detached mode

```bash
docker run -d nginx
```

Runs the container in the background.

### -i – Interactive mode

Keeps standard input open.

### -t – TTY

Allocates a terminal inside the container.

### -it – Interactive terminal

```bash
docker run -it alpine sh
```

Starts an interactive shell attached to the terminal.

### -dit – Detached interactive terminal

```bash
docker run -dit alpine sh
```

Starts a shell in the background while keeping its input open and allocating a terminal.

The shell remains running, so the container stays alive.

### Difference between docker run and docker exec

`docker run`:

- Creates a new container.
- Starts the container.
- Executes its configured command.

`docker exec`:

- Runs another process inside an existing running container.
- Does not create a new container.

Example:

```bash
docker exec -it app1 sh
```

Opens an interactive shell inside an existing container.

### When should we use -dit?

Useful for:

- Networking experiments.
- Interactive troubleshooting.
- Keeping a shell-based test container alive.
- Practising Linux commands inside containers.

For normal production applications such as Java, Nginx or database servers, `-d` is generally sufficient. Use `-i` and `-t` only when needed.

---

## 11. Important Docker Networking Commands Cheat Sheet

| Command | Purpose |
|---|---|
| `docker network ls` | List Docker networks |
| `docker network inspect bridge` | Inspect a network |
| `docker network create app-network` | Create a bridge network |
| `docker network rm app-network` | Remove a network |
| `docker network connect app-network app1` | Connect an existing container |
| `docker network disconnect app-network app1` | Disconnect a container |
| `docker network prune` | Remove unused networks |
| `docker exec app1 ping database` | Test connectivity by hostname |
| `docker inspect app1` | Inspect container configuration |
| `docker ps` | List running containers |
| `docker ps -a` | List all containers |

---

## 12. Mapping Docker Networking to webMethods

Consider an architecture with:

- webMethods Integration Server
- Universal Messaging
- Oracle Database

These components need to communicate using hostnames, IP addresses and listening ports.

Conceptually:

| webMethods Environment | Docker Networking Concept |
|---|---|
| IS connecting to UM | Application container connecting to another container |
| IS connecting to Oracle | Container-to-container connectivity |
| Server hostname | Container/service name |
| Server IP address | Container IP |
| Firewall rules | Network access controls |
| Multiple network segments | Network segmentation |

This is a conceptual mapping, not an assertion that every webMethods component can be deployed using any Docker configuration. Vendor-supported deployment requirements must be checked separately.

---

## 13. Interview Questions

**Q1. What is a Docker bridge network?**

A bridge network is a virtual network that allows containers connected to it to communicate with each other.

**Q2. What is the difference between the default bridge and a user-defined bridge?**

A user-defined bridge provides automatic container-name DNS resolution and more flexible network management.

**Q3. How do containers communicate with each other?**

Containers connected to the same user-defined bridge can communicate using container names and listening ports.

**Q4. What is Docker embedded DNS?**

It resolves container or service names to their IP addresses within user-defined networks.

**Q5. Can a container belong to multiple Docker networks?**

Yes. Docker supports multiple network attachments for a container.

**Q6. How do you connect an existing container to a network?**

```bash
docker network connect app-network app1
```

**Q7. How do you disconnect a container?**

```bash
docker network disconnect app-network app1
```

**Q8. How do you troubleshoot container network connectivity?**

I check network membership, inspect the Docker network, verify IP addresses, test DNS resolution, and test connectivity using tools such as ping and nc.

**Q9. Does a container need a public IP to communicate with another container on the same bridge?**

No. Containers communicate using private IP addresses within the Docker network.

**Q10. What does `172.19.0.1` represent in our experiment?**

It is the gateway of our Docker bridge network, not the Mac's Wi-Fi router.

**Q11. What does `docker run -dit` mean?**

Detached, interactive and TTY. It runs a shell-based container in the background while keeping its input open and allocating a terminal.

**Q12. What is the difference between docker run and docker exec?**

`docker run` creates and starts a new container. `docker exec` executes another command inside an existing running container.

---

## 14. Revision Checklist

- [ ] Explain bridge networking without notes.
- [ ] Explain default bridge vs user-defined bridge.
- [ ] Create a custom bridge network.
- [ ] Connect two containers to the same network.
- [ ] Test container communication using names.
- [ ] Explain Docker embedded DNS.
- [ ] Explain subnet and gateway.
- [ ] Demonstrate network isolation.
- [ ] Connect a container to multiple networks.
- [ ] Disconnect a container from a network.
- [ ] Explain `-d`, `-i`, `-t` and `-dit`.
- [ ] Explain the difference between `docker run` and `docker exec`.

---

## 15. Next Learning Topic

**Docker Networking – Port Publishing and Host-to-Container Communication**

Topics:

1. Container IP vs host IP.
2. Host port vs container port.
3. Docker `-p` option.
4. How a Mac browser reaches a container.
5. Port conflicts.
6. Troubleshooting connection-refused errors.

