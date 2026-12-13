<div align="center">

# Kata 5 · Load Balancing with NGINX and Consul

**Same URLs, moving replicas.**<br>
A Java PC builder split into two services, each running as a group of replicas that NGINX discovers at runtime through Consul's DNS SRV records.

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.x-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![NGINX](https://img.shields.io/badge/NGINX-1.28-009639?style=for-the-badge&logo=nginx&logoColor=white)
![Consul](https://img.shields.io/badge/Consul-1.20-F24C53?style=for-the-badge&logo=consul&logoColor=white)
![Docker](https://img.shields.io/badge/Docker_Compose-v2-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![JUnit](https://img.shields.io/badge/JUnit-5.11-25A162?style=for-the-badge&logo=junit5&logoColor=white)

![Tests](https://img.shields.io/badge/tests-13_passing-brightgreen?style=flat-square)
![Verification](https://img.shields.io/badge/verify.sh-all_checks_passing-brightgreen?style=flat-square)
[![Repetition](https://img.shields.io/badge/repetition-3_of_3-brightgreen?style=flat-square)](#repetition-history)

[Quick start](#build-and-run) · [Architecture](#architecture-and-design-decisions) · [Verification](#verification-and-tests) · [Limitations](#current-scope-and-limitations)

</div>

---

## Table of contents

| | Section | | Section |
| :-: | --- | :-: | --- |
| 1 | [Objective](#objective) | 7 | [Project structure](#project-structure) |
| 2 | [Requirements and dependencies](#requirements-and-dependencies) | 8 | [Verification and tests](#verification-and-tests) |
| 3 | [Build and run](#build-and-run) | 9 | [Repetition history](#repetition-history) |
| 4 | [Routes, ports, and topology](#routes-ports-and-topology) | 10 | [Current scope and limitations](#current-scope-and-limitations) |
| 5 | [Architecture and design decisions](#architecture-and-design-decisions) | 11 | [Explanatory video](#explanatory-video) |
| 6 | [How discovery works](#how-discovery-works) | | |

---

## Objective

NGINX is the single entry point. Each public route sends its requests to a different group of replicas, defined by its own `upstream` block. The replicas register themselves in **Consul** with an HTTP health check, and NGINX discovers them at runtime through Consul's **DNS SRV** records. When replicas are stopped or added, the distribution changes **without editing the configuration or reloading NGINX**, while the client keeps using the same URLs.

> [!NOTE]
> This README documents **repetition 3**, tagged as [`v3.0.0`](https://github.com/Reivajh06/kata5/tree/d78613717218a15e02801eebe92224059235158c). It repeats the same deployment with the same upstreams, and its variation is the **routing key**: the public path prefixes that pick each upstream are now `/inventory/` and `/builder/` instead of `/api/inventory/` and `/api/evaluate`.

The domain is a simple PC builder, split into two services:

- 📦 **inventory**: a read-only catalog of PC components.
- 🧮 **builder**: receives a build (a list of components) and returns its total price, its incompatibilities, and the component types still missing.

The exercise focuses on:

- 🔀 **Routing** each public path to its own upstream, separately from the distribution *inside* each upstream
- 🧭 **Discovering** the replicas of each service through Consul's DNS SRV records
- ❤️ **Registering** every replica with a unique identifier and an HTTP check on `/health`
- 🔁 **Observing** how the distribution changes when replicas are stopped and added while NGINX keeps running

Both services are stateless: the catalog is generated identically on every startup, and the builder is a pure function. Any replica can therefore handle any request, and all of them return the same result for the same query.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Requirements and dependencies

| Requirement or dependency | Version | Purpose |
| --- | :-: | --- |
| JDK | `21` | Compile and run the services locally |
| Apache Maven | `3.x` | Resolve dependencies, compile, and run tests |
| Docker with Docker Compose | Compose `v2` | Build the images and run the whole deployment |
| `io.javalin:javalin` | `7.3.0` | HTTP server for both services |
| `com.google.code.gson:gson` | `2.15.0` | JSON serialization |
| `org.junit.jupiter:junit-jupiter` | `5.11.4` | Run the automated tests |
| `maven-surefire-plugin` | `3.5.2` | Discover and execute the JUnit tests |
| `hashicorp/consul` image | `1.20` | Service registry, health checks, and DNS interface |
| `nginx:1.28-alpine` image | `1.28` | Entry point with dynamic upstreams |

The libraries and plugins are declared in the parent [`pom.xml`](pom.xml), and the images in [`compose.yaml`](compose.yaml).

> [!NOTE]
> Deploying only needs Docker. The services are compiled **inside** the image by a multi-stage [`Dockerfile`](Dockerfile), so JDK and Maven are only required to build or test locally.

> [!IMPORTANT]
> The kata requires open source NGINX **1.27.3 or later**: earlier open source versions do not support `server ... resolve` inside an `upstream` block.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Build and run

> [!TIP]
> Run every command from the repository root, where the parent `pom.xml` and `compose.yaml` are located.

| Goal | Command |
| --- | --- |
| Run all tests | `mvn test` |
| Build the images and start the deployment | `docker compose up -d --build` |
| Run the kata verification | `bash scripts/verify.sh` |
| Add an inventory replica | `docker compose up -d --scale inventory=3 --no-recreate inventory` |
| Stop and remove everything | `docker compose down` |

```shell
docker compose up -d --build
```

Once the containers are up:

| Page | URL |
| --- | --- |
| 🖥️ Frontend (through NGINX) | http://localhost:8082 |
| 🧭 Consul UI | http://localhost:8500 |

The published ports can be changed without editing any file, for example `PUBLIC_PORT=9090 CONSUL_PORT=9500 docker compose up -d`.

<details>
<summary><b>Running the services without Docker</b></summary>

<br>

```shell
mvn -T 2 compile exec:java
```

This starts both services from the parent project (inventory on `5000`, builder on `5001`). Without the `CONSUL_URL` environment variable they skip Consul registration, so they can be tried on their own. In IntelliJ IDEA, open the repository as a Maven project with JDK 21 and run each module's `reivajh06.kata5.Main`.

</details>

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Routes, ports, and topology

| Public route | Routing key (`location`) | Path on the replica | NGINX upstream | Consul service | SRV query | Internal port | Replicas |
| --- | --- | --- | :-: | :-: | --- | :-: | :-: |
| `GET /inventory/catalog` | `/inventory/` | `/api/inventory/catalog` | `inventory` | `inventory` | `_inventory._tcp.service.consul` | `5000` | 2 |
| `POST /builder/evaluate` | `/builder/` | `/api/evaluate` | `builder` | `builder` | `_builder._tcp.service.consul` | `5001` | 2 |
| `/` (static frontend) | `/` | — | — | — | — | — | — |

| Component | Port | Published on the host |
| --- | :-: | :-: |
| NGINX | `80` | `8082` (`PUBLIC_PORT`) |
| Consul HTTP API and UI | `8500` | `8500` (`CONSUL_PORT`) |
| Consul DNS | `8600` | No |
| inventory replicas | `5000` | No |
| builder replicas | `5001` | No |

```mermaid
flowchart LR
    Client["Browser / verify.sh"] -->|":8082"| NGINX
    NGINX -->|"/inventory/"| Inv["inventory replicas"]
    NGINX -->|"/builder/"| Bld["builder replicas"]
    NGINX -. "DNS SRV queries (:8600)" .-> Consul[(Consul)]
    Inv -. "register + /health every 5 s" .-> Consul
    Bld -. "register + /health every 5 s" .-> Consul
```

All containers share the default Compose network, and only NGINX and Consul publish ports. Every replica advertises its own container IP, which both Consul (for the health check) and NGINX (for the requests) can reach.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Architecture and design decisions

The project is a **multi-module Maven** build:

| Module | Deployed | Contents |
| --- | :-: | --- |
| `components-service` | No (shared library) | Domain model, sample catalog, and the `JavalinServiceApi` base class with `/health`, `X-Node`, and Consul registration |
| `inventory-service` | ✅ | `JavalinInventoryApi` and the `GetCatalog` endpoint |
| `pc-builder-service` | ✅ | `JavalinPcBuilderApi`, the `PostEvaluate` endpoint, and the `Evaluation` result |

```mermaid
flowchart TD
    Inv["inventory-service: JavalinInventoryApi"] --> Base
    Bld["pc-builder-service: JavalinPcBuilderApi"] --> Base
    Base["JavalinServiceApi: /health, X-Node, registration"] --> Port["ServiceApi (port)"]
    Base --> Consul["ConsulRegistration"]
    Inv --> Domain["Component, Inventory, SampleInventory (domain)"]
    Bld --> Domain
```

### Stateless replicas

Replicas may **hold** data, but they must not **own** mutable state. The catalog is seeded identically on every startup, and the builder computes its answer only from the request. A cart or a stock counter kept in memory would differ between replicas, because each request may reach a different one.

### Everything a replica needs lives in one base class

`JavalinServiceApi` adds what the kata requires of every replica:

- **`GET /health`**, which returns `200` for Consul's HTTP check.
- **An `X-Node` header** on every response, so clients can tell which replica answered. Its value is `<service>-<container hostname>`, or the `NODE_ID` environment variable when set.
- **Registration in Consul** on startup and deregistration on shutdown, only when `CONSUL_URL` is set.

`JavalinInventoryApi` and `JavalinPcBuilderApi` only declare their endpoints and their Consul name (`"inventory"`, `"builder"`).

### One image, two services

The [`Dockerfile`](Dockerfile) is built from the repository root with `--build-arg MODULE=<module>`, so Maven's reactor can also build the shared `components-service`. Compose builds it twice, once per service, and starts two replicas of each.

### The routing key belongs to NGINX, not to the services

The public prefix that picks an upstream is decoupled from the path each service serves. A `location` matches the public prefix, and the URI in its `proxy_pass` replaces that prefix with the service's own path:

```nginx
location /inventory/ {
    proxy_pass http://inventory/api/inventory/;   # /inventory/catalog -> /api/inventory/catalog
}

location /builder/ {
    proxy_pass http://builder/api/;               # /builder/evaluate  -> /api/evaluate
}
```

Changing the routing key therefore only touches `nginx.conf` and its clients (the frontend and `verify.sh`); the services, their tests, and their Consul registration stay the same.

### Self-registration over static configuration

Each replica registers itself through the Consul agent's HTTP API. Adding a replica is therefore just `--scale`: a new container announces itself, with nothing to edit in Consul or NGINX.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## How discovery works

```mermaid
sequenceDiagram
    participant R as Replica
    participant C as Consul
    participant N as NGINX
    participant U as Client
    R->>C: PUT /v1/agent/service/register (ID, name, IP, port, check)
    loop every 5 s
        C->>R: GET /health
    end
    N->>C: SRV _inventory._tcp.service.consul (cached ≤ 5 s)
    C-->>N: healthy replicas (IP and port)
    U->>N: GET /inventory/catalog
    N->>R: GET /api/inventory/catalog (round-robin)
    R-->>U: response with X-Node
```

1. **Registration.** On startup, each replica sends its unique ID, service name, container IP, port, and an HTTP check on `/health` (every `5s`, `DeregisterCriticalServiceAfter` `1m`) to the Consul agent.
2. **Health.** Consul only announces replicas whose check passes. A replica that shuts down deregisters itself; one that dies without deregistering stops being announced once its check fails.
3. **Resolution.** Each upstream has a shared memory `zone` and a server with `service=` and `resolve`:

   ```nginx
   resolver consul:8600 valid=5s ipv6=off;

   upstream inventory {
       zone inventory 64k;
       server service.consul service=_inventory._tcp resolve;
   }
   ```

   Because the `service=` value contains dots, NGINX queries `_inventory._tcp.service.consul` literally, which is the RFC 2782 format Consul uses to publish healthy instances. `valid=5s` caps how long NGINX caches the answer.
4. **Routing.** Each `location` matches its routing key (`/inventory/` or `/builder/`), rewrites it to the service's path, and sends the request to its own upstream, where NGINX balances requests with round-robin.
5. **Fast failover.** `proxy_connect_timeout 1s` stops a request from hanging on a replica that has just died but is still in the DNS cache: NGINX gives up after 1 s and retries the next replica.

> [!NOTE]
> A change in replicas shows up within about **10 s** at most: the 5 s health check interval plus the 5 s DNS cache.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Project structure

<details open>
<summary><b>Source tree</b></summary>

```text
kata5/
├── pom.xml                                   Parent POM: modules, shared dependencies, JUnit
├── Dockerfile                                Multi-stage image for any service module
├── compose.yaml                              Consul, 2 replicas per service, NGINX
├── nginx/nginx.conf                          Dynamic upstreams and routes
├── frontend/index.html                       Catalog, builder, and replica visualization
├── scripts/verify.sh                         Kata verification through NGINX
├── components-service/src/
│   ├── main/java/reivajh06/kata5/
│   │   ├── JsonHandler.java
│   │   ├── SampleInventory.java
│   │   ├── domain/
│   │   │   ├── Inventory.java
│   │   │   └── model/
│   │   │       ├── Component.java
│   │   │       ├── ComponentType.java
│   │   │       └── Dimension.java
│   │   ├── ports/
│   │   │   └── ServiceApi.java
│   │   └── adapters/
│   │       ├── JavalinServiceApi.java
│   │       └── ConsulRegistration.java
│   └── test/java/reivajh06/kata5/
│       ├── SampleInventoryTest.java
│       └── adapters/JavalinServiceApiTest.java
├── inventory-service/src/
│   ├── main/java/reivajh06/kata5/
│   │   ├── Main.java
│   │   ├── JavalinInventoryApi.java
│   │   └── endpoints/GetCatalog.java
│   └── test/java/reivajh06/kata5/InventoryApiTest.java
└── pc-builder-service/src/
    ├── main/java/reivajh06/kata5/
    │   ├── Main.java
    │   ├── JavalinPcBuilderApi.java
    │   ├── Evaluation.java
    │   └── endpoints/PostEvaluate.java
    └── test/java/reivajh06/kata5/PcBuilderApiTest.java
```

</details>

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Verification and tests

### Automated tests

`mvn test` was run on **13 December 2026** for this revision: **13 tests, 0 failures, 0 errors**.

| Test suite | Tests | Main checks |
| --- | :-: | --- |
| `SampleInventoryTest` | 3 | Every replica builds the same catalog, names are unique, every incompatibility points to an existing component |
| `JavalinServiceApiTest` | 3 | `/health` answers `200`, every response carries the same `X-Node`, subclass endpoints are served |
| `InventoryApiTest` | 3 | The catalog returns the sample data, repeated requests return the same body, responses are tagged `inventory-…` |
| `PcBuilderApiTest` | 4 | An empty build costs `0`, the total is the sum of the components, the same build gives the same evaluation, responses are tagged `builder-…` |

The service tests start a real Javalin server on a free port and call it over HTTP. They run without Consul, because `CONSUL_URL` is not set.

### Kata verification

[`scripts/verify.sh`](scripts/verify.sh) runs the kata's expected verification against the running deployment, only through NGINX, and fails with a clear message when a check does not hold:

1. **Distribution:** 12 requests per route. At least 2 replicas answer, all from the route's own group, and the response body is identical on every replica.
2. **Removal:** stops an inventory replica and waits until it stops receiving traffic. Its route keeps answering with the healthy replicas, and the builder route is still served by its own group.
3. **Addition:** creates a brand new inventory replica and waits until it starts receiving requests, without touching NGINX.

Output recorded on **13 December 2026**:

```text
== 1. Distribution (12 requests per route)
            6 inventory-00bc72ec9f10
            6 inventory-9222afd6830e
PASS  inventory: 2 replicas, all requests answered, same result on every replica
            6 builder-424d4cf226ab
            6 builder-c770418adcc5
PASS  builder: 2 replicas, all requests answered, same result on every replica
== 2. Stopping an inventory replica
      stopped inventory-00bc72ec9f10
      traffic moved off inventory-00bc72ec9f10 after 4s
           12 inventory-9222afd6830e
PASS  inventory: 1 replicas, all requests answered, same result on every replica
            6 builder-424d4cf226ab
            6 builder-c770418adcc5
PASS  builder: 2 replicas, all requests answered, same result on every replica
== 3. Adding a new inventory replica
      new replica receiving requests after 5s
            6 inventory-9222afd6830e
            6 inventory-a5b3b7d4e547
PASS  inventory: 2 replicas, all requests answered, same result on every replica
== All checks passed
```

| Change | Repetition 1 | Repetition 2 | Repetition 3 | Why |
| --- | :-: | :-: | :-: | --- |
| Replica stopped | 2 s | 3 s | 4 s | The replica deregisters on shutdown. While NGINX still has it cached, `proxy_connect_timeout 1s` sends requests to the other replica, so none fail. |
| Replica added | 9 s | 4 s | 5 s | Container startup, the first passing health check, and the DNS cache expiring (`valid=5s`). The time depends on where the new replica lands in the 5 s health check and DNS cache cycles, so it varies between runs, up to about 10 s. |

### Visual verification

The frontend at http://localhost:8082 shows, for each service, a bar split by replica with a **Send 10 requests** button, and a live list of the latest requests with the replica that answered each one. Stopping or adding replicas while the page is open shows the split changing.

<details>
<summary><b>Manual verification commands</b></summary>

<br>

```shell
# Distribution: which replica answered each request
for i in $(seq 10); do curl -s -D - -o /dev/null localhost:8082/inventory/catalog | grep -i x-node; done | sort | uniq -c
for i in $(seq 10); do curl -s -D - -o /dev/null -X POST --data '[]' localhost:8082/builder/evaluate | grep -i x-node; done | sort | uniq -c

# Removal: stop a replica and repeat the loops
docker compose ps inventory
docker stop kata5-inventory-1

# Addition: add a replica and repeat the loops
docker compose up -d --scale inventory=3 --no-recreate inventory

# Healthy instances in Consul, and the SRV records NGINX queries
curl -s 'localhost:8500/v1/health/service/inventory?passing'
docker run --rm --network kata5_default alpine sh -c "apk add -q bind-tools && dig @consul -p 8600 _inventory._tcp.service.consul SRV +short"
```

Each SRV line is one healthy replica: priority, weight, port, and target, for example `1 1 5000 ac1a0005.addr.dc1.consul.`

</details>

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Repetition history

### Repetition 3

Repetition 3 is tagged as [`v3.0.0`](https://github.com/Reivajh06/kata5/tree/d78613717218a15e02801eebe92224059235158c) and was developed on the [`v3`](https://github.com/Reivajh06/kata5/tree/v3) branch. It rebuilds the same deployment with the same upstreams, starting from an empty project, and adds one variation: the routing key of each upstream. Its development can be followed through these commits:

| Commit | Third-repetition milestone |
| --- | --- |
| `060e969` | Cleared the project to rebuild the deployment from scratch |
| `ec5c7f1` | Defined the parent POM and the module structure |
| `d5248ea` | Added the PC component domain model and sample inventory |
| `ab4130f` | Created the shared Javalin service base with health check, `X-Node` header, and Consul registration |
| `c5727d6` | Implemented the inventory service catalog endpoint |
| `0d489ec` | Implemented the builder service evaluate endpoint |
| `6ffafc0` | Added the Docker image and the Compose deployment with Consul |
| `370c6ca` | Configured NGINX dynamic upstreams through Consul DNS SRV |
| `5c198be` | Added the frontend that shows which replica answers |
| `c164d0c` | Added the service tests and the kata verification script |
| `d786137` | **Variation:** changed the routing keys from `/api/inventory/` and `/api/evaluate` to `/inventory/` and `/builder/` in `nginx/nginx.conf`, `frontend/index.html`, and `scripts/verify.sh` |

### Repetition 2

Repetition 2 is tagged as [`v2.0.0`](https://github.com/Reivajh06/kata5/tree/661523f361816bfedf87b304f9d5e7ff801de220) and was developed on the [`v2`](https://github.com/Reivajh06/kata5/tree/v2) branch. It rebuilds the same deployment with the same upstreams, starting from an empty project, and adds one variation: the public NGINX port. Its development can be followed through these commits:

| Commit | Second-repetition milestone |
| --- | --- |
| `1bc7883` | Cleared the project to rebuild the deployment from scratch |
| `934b95b` | Defined the parent POM and the module structure |
| `c91bcc5` | Added the PC component domain model and sample inventory |
| `2dd8455` | Created the shared Javalin service base with health check, `X-Node` header, and Consul registration |
| `4bc89b1` | Implemented the inventory service catalog endpoint |
| `f4687b3` | Implemented the builder service evaluate endpoint |
| `e1713ef` | Added the Docker image and the Compose deployment with Consul |
| `1fa7b3a` | Configured NGINX dynamic upstreams through Consul DNS SRV |
| `de48033` | Added the frontend that shows which replica answers |
| `44bf2f2` | Added the service tests and the kata verification script |
| `661523f` | **Variation:** changed the public NGINX port from `8081` to `8082` in `compose.yaml` and `scripts/verify.sh` |

### Repetition 1

Repetition 1 is tagged as [`v1.0.0`](https://github.com/Reivajh06/kata5/tree/f00739356c5d0fbbcb3172b91591e34c35d464de). Its development can be followed through these commits:

| Commit | First-repetition milestone |
| --- | --- |
| `47d3997` | Defined the project structure |
| `d2cee25` | Added the PC component domain classes |
| `963a01e` | Added the read-only inventory |
| `d1feb05` | Implemented the Javalin inventory API |
| `91b32ac` | Added the catalog endpoint and JSON handling |
| `d2fc8fc` | Moved the domain into the shared `components-service` module |
| `3bd796a` | Created the shared `JavalinServiceApi` base class |
| `9c44469` | Implemented the builder's evaluate endpoint |
| `4013264` | Added the `/health` endpoint to the base class |
| `d8b205c` | Added Consul registration, NGINX dynamic upstreams, and the Compose deployment |
| `3969c64` | Added the frontend that shows which replica answers |
| `4aec4c6` | Added the service tests and the kata verification script |
| `f007393` | Added the README and returned `400` for malformed builds |

Each finished repetition is marked with a tag. Open a tag to browse the code exactly as it was at the end of that repetition.

| Repetition | Tag | Variation | Status |
| :-: | :-: | --- | --- |
| 1 | [`v1.0.0`](https://github.com/Reivajh06/kata5/tree/f00739356c5d0fbbcb3172b91591e34c35d464de) | — | ✅ Implemented and verified |
| 2 | [`v2.0.0`](https://github.com/Reivajh06/kata5/tree/661523f361816bfedf87b304f9d5e7ff801de220) | Public port `8081` → `8082` | ✅ Implemented and verified |
| 3 | [`v3.0.0`](https://github.com/Reivajh06/kata5/tree/d78613717218a15e02801eebe92224059235158c) | Routing keys `/api/inventory/`, `/api/evaluate` → `/inventory/`, `/builder/` | ✅ Implemented and verified |

> [!IMPORTANT]
> The assignment requires redoing the same deployment at least three times with the same upstreams, checking the distribution, the removal, and the addition of replicas in each repetition, and introducing only small variations.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Current scope and limitations

| Area | Status |
| --- | --- |
| Two upstreams with their own public routes | ✅ Implemented and verified |
| Discovery through Consul DNS SRV, without reloading NGINX | ✅ Implemented and verified |
| Self-registration with unique IDs and `/health` checks | ✅ Implemented and tested |
| Replica identification through `X-Node` | ✅ Implemented and tested |
| Client script and visual frontend | ✅ Implemented and verified |
| Input validation of builds | ⚠️ Minimal, by design (see below) |
| Production-grade Consul cluster | 💡 Out of scope |

- **Consul in development mode:** Consul runs with `-dev` (a single node without persistence). That is enough for the kata, but not for production.
- **Incompatibilities not filtered by the build:** the builder returns every component's incompatibility list, whether or not the other component is in the build. The frontend sorts them into "conflicts in your build" and "avoid adding".
- **Minimal input validation, by design:** malformed JSON returns `400`, but valid JSON with incomplete components (`[{}]`, `[null]`) or with two components of the same name returns `500`. There is no further validation because:
  - The only clients of `/builder/evaluate` are the frontend and `scripts/verify.sh`, and both send components exactly as they come from the catalog, each one at most once. Those cases do not happen in the submitted system.
  - It does not affect the kata's goal: NGINX does not retry on a `500` (`proxy_next_upstream` only reacts to connection errors and timeouts), so a bad request neither spreads to other replicas nor makes a healthy replica look down.
  - The domain is only the pretext for the load balancing, and the effort went into NGINX and Consul.

  If the API were opened to clients we do not control, each component's required fields should be validated right after deserializing (returning `400`), and repeated components should be allowed in the evaluation.
- **Component names as identifiers:** incompatibilities reference components by name. The sample data is built in code, and a test checks that names are unique and that every reference exists.

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>

## Explanatory video

> [!WARNING]
> **Video link: pending publication.** The assignment requires a video of no more than **7 minutes**, and its link must be added here before final submission.

The video should cover:

- [ ] Routing by path (the routing key) compared with distribution inside each upstream
- [ ] How a replica registers itself in Consul and how its `/health` check works
- [ ] The NGINX `zone`, `resolver`, and `server ... service= resolve` configuration
- [ ] The SRV records Consul returns for each service
- [ ] The distribution between replicas, using `X-Node`
- [ ] Stopping a replica: its route keeps answering and the other route is unaffected
- [ ] Adding a replica while NGINX is running
- [ ] Why changes take seconds to show up (health check interval and DNS cache)
- [ ] The repetition process

<p align="right"><a href="#kata-5--load-balancing-with-nginx-and-consul">↑ Back to top</a></p>
