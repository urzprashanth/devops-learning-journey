
# Docker Commands Cheat Sheet – Level 1 & Level 2

## 1. Docker Installation and Verification

| Command | Purpose |
|---|---|
| `docker --version` | Check Docker version |
| `docker info` | Display Docker environment information |
| `docker system info` | Display Docker system information |
| `docker run hello-world` | Run the test container |
| `docker help` | Display Docker CLI help |

## 2. Working with Docker Images

| Command | Purpose |
|---|---|
| `docker images` | List locally available images |
| `docker image ls` | List images |
| `docker build -t my-java-app:v1 .` | Build image from Dockerfile |
| `docker build -t my-java-app:v2 .` | Build another image version |
| `docker image inspect my-java-app:v1` | Inspect image details |
| `docker image rm my-java-app:v1` | Remove an image |
| `docker save -o my-java-app-v1.tar my-java-app:v1` | Export image to TAR |
| `docker load -i my-java-app-v1.tar` | Import image from TAR |

**Note:** The `.` in `docker build` represents the current directory as the build context.

## 3. Working with Containers

| Command | Purpose |
|---|---|
| `docker ps` | List running containers |
| `docker ps -a` | List all containers, including stopped ones |
| `docker run hello-world` | Create and run a container |
| `docker run -d -p 8080:8080 --name java-container my-java-app:v1` | Run container in background |
| `docker run -it alpine sh` | Start an interactive Alpine container |
| `docker stop java-container` | Stop a running container |
| `docker start java-container` | Start an existing stopped container |
| `docker restart java-container` | Restart a container |
| `docker rm java-container` | Remove a stopped container |
| `docker rm -f java-container` | Force-remove a container |
| `docker rename old-name new-name` | Rename a container |

### Understanding the docker run Command

```bash
docker run -d -p 8080:8080 --name java-container my-java-app:v1
```

- `docker run` - Create and start a container.
- `-d` - Run in detached mode.
- `-p 8080:8080` - Map host port 8080 to container port 8080.
- `--name` - Assign a container name.
- `my-java-app:v1` - Image name and tag.

## 4. Container Logs and Troubleshooting

| Command | Purpose |
|---|---|
| `docker logs java-container` | View container logs |
| `docker logs -f java-container` | Follow logs continuously |
| `docker logs --tail 50 java-container` | Display last 50 log lines |
| `docker inspect java-container` | Inspect container configuration |
| `docker exec -it java-container sh` | Open shell inside running container |
| `docker stats` | Monitor container resource usage |
| `docker top java-container` | Display processes inside container |
| `docker port java-container` | Show port mappings |

### Troubleshooting Sequence

```bash
docker ps -a
docker logs java-container
docker inspect java-container
```

**Remember:** `docker ps` displays running containers only. Use `docker ps -a` to find stopped containers.

## 5. Dockerfile Instructions

These are instructions used inside a Dockerfile, not terminal commands.

| Instruction | Purpose |
|---|---|
| `FROM` | Specify base image |
| `WORKDIR` | Set working directory |
| `COPY` | Copy files into image |
| `RUN` | Execute commands during image build |
| `EXPOSE` | Document the application's listening port |
| `CMD` | Specify default startup command |
| `ENTRYPOINT` | Define the main executable |

### Our Java Dockerfile

```dockerfile
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY src/HelloDocker.java .

RUN javac --add-modules jdk.httpserver HelloDocker.java

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "HelloDocker"]
```

## 6. Docker Compose Commands

| Command | Purpose |
|---|---|
| `docker compose version` | Check Compose version |
| `docker compose up` | Create and start services |
| `docker compose up -d` | Start services in background |
| `docker compose up -d --build` | Build images and start services |
| `docker compose ps` | List Compose containers |
| `docker compose logs` | Display service logs |
| `docker compose logs -f` | Follow service logs |
| `docker compose stop` | Stop services |
| `docker compose start` | Start existing stopped services |
| `docker compose restart` | Restart services |
| `docker compose down` | Stop and remove containers and networks |
| `docker compose down -v` | Also remove Compose-managed named and anonymous volumes |

### Our Compose Configuration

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

## 7. Docker Volumes Commands

### Create and Inspect Volumes

| Command | Purpose |
|---|---|
| `docker volume create java-data` | Create named volume |
| `docker volume ls` | List volumes |
| `docker volume inspect java-data` | Inspect volume details |
| `docker volume rm java-data` | Remove a volume |
| `docker volume prune` | Remove unused anonymous volumes |
| `docker volume prune -a` | Remove all unused volumes, including named volumes |

### Run a Container with a Named Volume

```bash
docker run -it \
  --name volume-test \
  -v java-data:/data \
  alpine sh
```

### Inside the Container

```bash
echo "Hello from Docker Volume" > /data/test.txt

cat /data/test.txt

exit
```

### Remove the First Container

```bash
docker rm volume-test
```

### Start Another Container Using the Same Volume

```bash
docker run -it \
  --name volume-test-2 \
  -v java-data:/data \
  alpine sh
```

### Verify Data Persistence

```bash
cat /data/test.txt
```

Expected output:

```text
Hello from Docker Volume
```

This demonstrates that data persists independently of the original container.

## 8. Docker Storage Types

| Type | Example | Purpose |
|---|---|---|
| Named volume | `-v java-data:/data` | Persistent Docker-managed storage |
| Anonymous volume | `-v /data` | Docker-managed volume without an explicit name |
| Bind mount | `-v ~/docker-data:/data` | Map a host directory into a container |
| tmpfs | `--tmpfs /data` | Temporary in-memory storage |

## 9. Docker Cleanup Commands

| Command | Purpose |
|---|---|
| `docker container prune` | Remove stopped containers |
| `docker image prune` | Remove dangling images |
| `docker image prune -a` | Remove unused images |
| `docker volume prune` | Remove unused volumes |
| `docker network prune` | Remove unused networks |
| `docker system df` | Show Docker disk usage |
| `docker system prune` | Clean up unused Docker resources |
| `docker system prune -a --volumes` | Aggressive cleanup of unused resources, including volumes |

**Warning:** Cleanup commands can permanently remove resources. In particular, volume prune commands can delete data in unused volumes. Check what you need before running them.

## 10. Linux and Java Commands Used Alongside Docker

| Command | Purpose |
|---|---|
| `pwd` | Display current directory |
| `ls` | List files |
| `cd directory-name` | Change directory |
| `mkdir folder-name` | Create directory |
| `touch filename` | Create empty file |
| `cat filename` | Display file contents |
| `find . -name .DS_Store` | Find macOS metadata files |
| `javac --add-modules jdk.httpserver src/HelloDocker.java` | Compile Java program |
| `java --add-modules jdk.httpserver -cp src HelloDocker` | Run Java program |

## 11. Git Commands Used for GitHub

| Command | Purpose |
|---|---|
| `git status` | Check working tree status |
| `git branch --show-current` | Display current branch |
| `git add .` | Stage all changes |
| `git add filename` | Stage a specific file |
| `git commit -m "message"` | Create a commit |
| `git pull --rebase origin main` | Fetch and rebase local commits on remote changes |
| `git push origin main` | Push commits to GitHub |
| `git log --oneline` | Display compact commit history |

### Typical Git Workflow

```bash
git status
git add .
git commit -m "Add Docker learning notes"
git pull --rebase origin main
git push origin main
```

## 12. Quick Reference – Most Important Docker Commands

```bash
# Docker version and information
docker --version
docker info

# Images
docker images
docker build -t my-app:v1 .

# Containers
docker run -d -p 8080:8080 --name my-container my-app:v1
docker ps
docker ps -a
docker stop my-container
docker start my-container
docker rm my-container

# Troubleshooting
docker logs my-container
docker logs -f my-container
docker inspect my-container
docker exec -it my-container sh
docker stats

# Compose
docker compose up -d --build
docker compose ps
docker compose logs -f
docker compose down

# Volumes
docker volume create my-volume
docker volume ls
docker volume inspect my-volume
docker volume rm my-volume

# Disk usage
docker system df
```

## 13. Docker Concepts Mapping to webMethods

| Docker Concept | Comparable webMethods / Platform Activity |
|---|---|
| Docker images | Available runtime image versions |
| Docker containers | Running runtime instances |
| Docker logs | Reviewing server logs |
| Docker exec | Accessing a runtime environment for troubleshooting |
| Docker stop | Stopping a runtime instance |
| Docker restart | Restarting a runtime instance |
| Docker volumes | Persistent storage for runtime data |
| Docker Compose | Defining multiple application services |
| Dockerfile | Defining how a runtime image is assembled |

**Note:** These are conceptual comparisons, not exact one-to-one product equivalents. Actual webMethods container deployment depends on supported product versions, IBM guidance and architecture.

## 14. Learning Progress

### Level 1 – Docker Fundamentals
- [x] Docker installation and verification
- [x] Docker images
- [x] Docker containers
- [x] Dockerfile
- [x] Port mapping
- [x] Container logs and troubleshooting
- [x] Docker Compose basics

### Level 2 – Docker Volumes
- [x] Named volumes
- [x] Volume persistence across container removal
- [x] Compose volume configuration
- [ ] Bind mounts
- [ ] Anonymous volumes
- [ ] Java application data persistence testing

### Upcoming Topics
- Docker networking
- Multi-stage builds
- Docker registries
- Advanced troubleshooting

---

**Useful Official Documentation**

- Docker CLI reference: https://docs.docker.com/reference/cli/docker/
- Dockerfile reference: https://docs.docker.com/reference/dockerfile/
- Docker Compose: https://docs.docker.com/compose/
- Docker volumes: https://docs.docker.com/engine/storage/volumes/
- Docker bind mounts: https://docs.docker.com/engine/storage/bind-mounts/
