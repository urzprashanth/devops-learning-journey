# Docker Runtime Security and Production Hardening

## 1. Principle of least privilege

Give a container only the permissions and resources its application
needs. Runtime hardening reduces the potential impact of application
compromise and helps prevent excessive resource consumption.

## 2. Important controls

  ------------------------------------------------------------------------
  Option                               Purpose
  ------------------------------------ -----------------------------------
  `--user UID:GID`                     Run as a specified user and group

  `--cap-drop=ALL`                     Drop Linux capabilities

  `--security-opt=no-new-privileges`   Prevent gaining additional
                                       privileges through mechanisms such
                                       as setuid

  `--read-only`                        Make the container root filesystem
                                       read-only

  `--tmpfs`                            Provide temporary writable
                                       memory-backed storage

  `--memory`                           Set a memory limit

  `--cpus`                             Limit CPU capacity available to the
                                       container

  `--pids-limit`                       Limit the number of tasks/processes
  ------------------------------------------------------------------------

Important details: - Root inside a container is not automatically
unrestricted root on the host, but running as root can increase the
impact of a compromise. - Drop only capabilities the application does
not need. - `--read-only` applies to the container root filesystem;
mounted volumes and tmpfs mounts have their own permissions. -
`--tmpfs /tmp` provides temporary writable storage that is not
persistent. - `--cpus=0.5` limits CPU capacity to approximately half a
CPU over time; it does not guarantee an exact 50% share at every
instant. - Exceeding a memory limit can result in the process/container
being terminated by OOM handling.

## 3. Hardened Java container exercise

First confirm the existing image:

``` bash
docker images maven-java-app
```

Run:

``` bash
docker run -d \
  --name secure-java-test \
  -p 8086:8080 \
  --user 10001:10001 \
  --cap-drop=ALL \
  --security-opt=no-new-privileges \
  --read-only \
  --tmpfs /tmp:rw,noexec,nosuid,size=64m \
  --memory=256m \
  --cpus=0.5 \
  --pids-limit=100 \
  -e JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60" \
  maven-java-app:v10
```

The numeric UID/GID runs the process as a non-root identity.
`JAVA_TOOL_OPTIONS` sets a JVM heap-sizing guideline; it does not set
the container memory limit.

## 4. Verify

``` bash
docker ps -a
curl http://localhost:8086
```

``` bash
docker inspect secure-java-test \
  --format='ReadonlyRootfs={{.HostConfig.ReadonlyRootfs}}'
```

``` bash
docker inspect secure-java-test \
  --format='Memory={{.HostConfig.Memory}} NanoCPUs={{.HostConfig.NanoCpus}} PidsLimit={{.HostConfig.PidsLimit}}'
```

``` bash
docker inspect secure-java-test \
  --format='CapDrop={{json .HostConfig.CapDrop}} SecurityOpt={{json .HostConfig.SecurityOpt}}'
```

``` bash
docker exec secure-java-test id
```

## 5. Test filesystem permissions

Writing to the read-only application directory should fail:

``` bash
docker exec secure-java-test sh -c 'touch /app/test.txt'
```

Writing to the writable tmpfs should succeed:

``` bash
docker exec secure-java-test sh -c 'touch /tmp/test.txt && echo "Write successful"'
```

If startup fails, inspect:

``` bash
docker logs secure-java-test
```

Do not assume every failure is caused by a security option; inspect the
exact error.

## 6. OpenShift conceptual mapping

  ------------------------------------------------------------------------
  Docker                               Kubernetes/OpenShift
  ------------------------------------ -----------------------------------
  `--user`                             `runAsUser`, `runAsNonRoot`

  `--read-only`                        `readOnlyRootFilesystem`

  `--cap-drop=ALL`                     `capabilities.drop: ["ALL"]`

  `--security-opt=no-new-privileges`   `allowPrivilegeEscalation: false`

  `--memory`                           Container memory limit

  `--cpus`                             Container CPU limit
  ------------------------------------------------------------------------

These are conceptual mappings, not exact one-to-one instructions.
OpenShift SCCs, assigned UIDs and cluster policies also matter. For
webMethods IS, MWS and UM, verify supported image/runtime requirements
before applying restrictions.

## 7. Cleanup

``` bash
docker rm -f secure-java-test
```

## 8. Key takeaways

-   Apply least privilege.
-   Run as non-root where supported.
-   Drop unnecessary capabilities.
-   Use a read-only root filesystem where possible.
-   Provide explicit writable paths.
-   Set appropriate CPU, memory and PID limits.
-   Test application compatibility, not just configuration.
