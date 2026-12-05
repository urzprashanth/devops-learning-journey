# Docker Level 2 – Volumes and Persistent Storage

## 1. What are Docker Volumes?

Docker volumes provide persistent storage for containers.

By default, data written inside a container's writable filesystem is associated with that container. When the container is removed, its writable layer is also removed.

Docker volumes allow us to store data independently of the container lifecycle.

### Why do we need Docker Volumes?

- To preserve application data.
- To retain database files.
- To store application-generated files.
- To persist logs and other required data.
- To share data between containers when appropriate.

## 2. Docker Storage Types

### 2.1 Named Volumes

Named volumes are managed by Docker and have user-defined names.

Create a volume:

```bash
docker volume create java-data
```

List volumes:

```bash
docker volume ls
```

Inspect volume:

```bash
docker volume inspect java-data
```

Mount volume:

```bash
docker run -it --name volume-test -v java-data:/data alpine sh
```

Here:
- `java-data` is the Docker volume.
- `/data` is the mount location inside the container.
- `alpine` is the Linux image.

### 2.2 Anonymous Volumes

Anonymous volumes are created without explicitly specifying a volume name.

Example:

```bash
docker run -it -v /data alpine sh
```

Docker generates a unique volume name.

### 2.3 Bind Mounts

Bind mounts connect a specific directory on the host machine to a directory inside the container.

Example:

```bash
docker run -it -v ~/docker-data:/data alpine sh
```

Here:
- `~/docker-data` is the directory on the Mac.
- `/data` is the directory inside the container.

Bind mounts are useful for development when we need to share source code or files between the host and container.

### 2.4 tmpfs Mounts

tmpfs mounts store temporary data in memory rather than persistent disk storage.

Example:

```bash
docker run -it --tmpfs /data alpine sh
```

Data in tmpfs does not persist after the container stops.

## 3. Practical Implementation

### Exercise 1 – Create a named volume

```bash
docker volume create java-data
docker volume ls
docker volume inspect java-data
```

### Exercise 2 – Mount volume to a container

```bash
docker run -it \
  --name volume-test \
  -v java-data:/data \
  alpine sh
```

Create a file inside the container:

```bash
echo "Hello from Docker Volume" > /data/test.txt
```

Read the file:

```bash
cat /data/test.txt
```

Expected output:

```text
Hello from Docker Volume
```

### Exercise 3 – Verify persistence

Exit the container:

```bash
exit
```

Remove the container:

```bash
docker rm volume-test
```

Create a new container using the same volume:

```bash
docker run -it \
  --name volume-test-2 \
  -v java-data:/data \
  alpine sh
```

Read the previous file:

```bash
cat /data/test.txt
```

Expected output:

```text
Hello from Docker Volume
```

Observation:

Even after removing the first container, the data remains available because the named volume exists independently of the container.

### Exercise 4 – Docker Compose volume configuration

Example `compose.yaml`:

```yaml
services:
  java-app:
    build:
      context: .
      dockerfile: Dockerfile

    image: my-java-app:v2

    container_name: java-compose-container

    ports:
      - "8080:8080"

    volumes:
      - java-data:/app/data

volumes:
  java-data:
```

Start application:

```bash
docker compose up -d --build
```

List volumes:

```bash
docker volume ls
```

Stop and remove containers:

```bash
docker compose down
```

Note: Named volumes are retained by default when using `docker compose down`.

To remove Compose-managed volumes:

```bash
docker compose down -v
```

**Warning:** Removing volumes can permanently delete application data.

## 4. Important Docker Commands

| Command | Purpose |
|---|---|
| `docker volume create` | Create volume |
| `docker volume ls` | List volumes |
| `docker volume inspect` | Inspect volume |
| `docker volume rm` | Remove volume |
| `docker volume prune` | Remove unused volumes |
| `docker inspect` | Inspect container mounts |
| `docker compose down` | Remove Compose containers and networks |
| `docker compose down -v` | Also remove Compose-managed volumes |

## 5. Named Volume vs Bind Mount

| Feature | Named Volume | Bind Mount |
|---|---|---|
| Storage location | Managed by Docker | Specified host directory |
| Host path selection | No | Yes |
| Persistent | Yes | Yes |
| Common usage | Application data | Development files |
| Management | Docker | User and host filesystem |

## 6. webMethods Real-World Mapping

### Universal Messaging (UM)

In containerized environments, UM requires appropriate persistent storage for its messaging data and other required runtime state.

Docker volume concepts help us understand how persistent storage can be separated from the container lifecycle.

### Integration Server (IS)

Persistent storage may be required for specific file-based application data, logs and configurations, depending on the supported deployment architecture.

### OpenShift Mapping

| Docker | OpenShift |
|---|---|
| Docker Volume | Persistent Volume |
| Volume mount | Pod volume mount |
| Named volume usage | Persistent Volume Claim |
| Container recreation | Pod recreation |

Note: Production webMethods deployments must follow the supported vendor-specific storage and recovery architecture.

## 7. Interview Questions

1. What is a Docker volume?
2. Why do we need Docker volumes?
3. What happens to container data when a container is deleted?
4. What is the difference between named and anonymous volumes?
5. What is the difference between volumes and bind mounts?
6. Can multiple containers share the same volume?
7. What is the purpose of docker volume inspect?
8. Does docker compose down delete named volumes?
9. What is the difference between Docker volumes and tmpfs?
10. What is the equivalent of Docker volumes in OpenShift?

## 8. Key Takeaways

- Containers have their own writable filesystem.
- Docker volumes provide persistent storage independently of container lifecycle.
- Named volumes are managed by Docker.
- Bind mounts connect host directories to containers.
- Anonymous volumes are automatically named.
- tmpfs provides temporary memory-backed storage.
- Docker Compose supports volume configuration.
- OpenShift uses Persistent Volumes and Persistent Volume Claims for persistent storage.

## 9. Learning Status

- [x] Created named volume.
- [x] Mounted volume to Alpine container.
- [x] Verified data persistence after container removal.
- [x] Configured named volume in Docker Compose.
- [ ] Practised bind mounts.
- [ ] Practised anonymous volumes.
- [ ] Completed Docker volume interview questions.