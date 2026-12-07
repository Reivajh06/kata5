# Kata 5: balanceo de carga dinámico con NGINX y Consul

## Objetivo

NGINX es el único punto de entrada y enruta cada ruta pública a un grupo de réplicas distinto (un bloque `upstream` por grupo). Las réplicas se registran en Consul con una comprobación de salud HTTP, y NGINX las descubre en tiempo de ejecución mediante los registros DNS SRV de Consul. Al detener o añadir réplicas, el reparto cambia sin editar la configuración ni recargar NGINX, mientras el cliente sigue usando las mismas URL.

El dominio es un configurador de PC sencillo, dividido en dos servicios:

- **inventory**: catálogo de componentes de solo lectura.
- **builder**: recibe una configuración (lista de componentes) y devuelve su precio total, las incompatibilidades y los tipos de componente que faltan.

Los dos servicios son sin estado: el catálogo se genera igual en cada arranque y el builder es una función pura. Por eso cualquier réplica puede atender cualquier petición y todas devuelven el mismo resultado para la misma consulta.

## Vídeo explicativo

> **Pendiente:** [enlace al vídeo](#) (máximo 7 minutos)

## Dependencias

| Componente | Versión |
|---|---|
| JDK | 21 |
| Maven | 3.9 o posterior |
| Docker con Docker Compose | Compose v2 |
| Javalin | 7.3.0 |
| Gson | 2.15.0 |
| JUnit Jupiter | 5.11.4 |
| Consul (imagen `hashicorp/consul`) | 1.20 |
| NGINX de código abierto (imagen `nginx:1.28-alpine`) | 1.28 (la kata exige 1.27.3 o posterior para `server ... resolve`) |

Para desplegar solo hacen falta Docker y Docker Compose, porque la compilación ocurre dentro de la imagen. JDK y Maven solo son necesarios para compilar o ejecutar los tests en local.

## Compilar y ejecutar

Desde la raíz del repositorio:

```bash
# Tests unitarios de los tres módulos
mvn test

# Compilar las imágenes y arrancar todo: Consul, 2 réplicas de cada servicio y NGINX
docker compose up -d --build
```

Después:

- Frontend (a través de NGINX): http://localhost:8081
- Interfaz de Consul: http://localhost:8500

Los puertos publicados se pueden cambiar sin editar ficheros, por ejemplo `PUBLIC_PORT=9090 CONSUL_PORT=9500 docker compose up -d`.

Para parar y eliminar todo: `docker compose down`.

También se puede arrancar un servicio suelto sin Docker (`mvn -T 2 compile exec:java` lanza los dos). En ese caso no se registra en Consul, porque la variable `CONSUL_URL` no está definida.

## Topología

```
                    host :8081 (PUBLIC_PORT)
                           │
                     ┌─────▼─────┐   DNS SRV (consul:8600)   ┌──────────┐
   navegador ───────►│   NGINX   │──────────────────────────►│  Consul  │◄── host :8500 (UI)
   verify.sh         └──┬─────┬──┘                           └────▲─────┘
                        │     │                                   │ registro + GET /health cada 5 s
       /api/inventory/  │     │  /api/evaluate                    │
                 ┌──────▼─┐ ┌─▼───────┐                           │
                 │inventory│ │ builder │ ───────────────────────────┘
                 │ x2 :5000│ │ x2 :5001│
                 └─────────┘ └─────────┘
          (todos en la red interna de Compose; solo NGINX y Consul publican puertos)
```

| Ruta pública | Upstream NGINX | Servicio en Consul | Consulta SRV | Puerto interno |
|---|---|---|---|---|
| `GET /api/inventory/catalog` | `inventory` | `inventory` | `_inventory._tcp.service.consul` | 5000 |
| `POST /api/evaluate` | `builder` | `builder` | `_builder._tcp.service.consul` | 5001 |
| `/` (frontend estático) | — | — | — | — |

Cómo funciona el descubrimiento:

1. **Registro.** Al arrancar, cada réplica se registra en el agente de Consul (`PUT /v1/agent/service/register`) con un ID único (`<servicio>-<hostname del contenedor>`), la IP del contenedor, su puerto y una comprobación HTTP sobre `/health` cada 5 s. Al pararse, se da de baja. Si muere sin darse de baja, la comprobación falla y Consul deja de anunciarla.
2. **Resolución.** Cada `upstream` tiene una `zone` compartida y un `server service.consul service=_<nombre>._tcp resolve`. Como el valor de `service=` contiene puntos, NGINX consulta literalmente `_<nombre>._tcp.service.consul`, que es el formato RFC 2782 con el que Consul publica las instancias sanas. El `resolver consul:8600 valid=5s` limita a 5 s la caché DNS.
3. **Conmutación rápida.** `proxy_connect_timeout 1s` evita que una petición se quede colgada en una réplica que acaba de morir pero sigue en la caché DNS: NGINX desiste en 1 s y reintenta en la siguiente réplica.

Por tanto, un cambio de réplicas se refleja en, como mucho, unos 10 s (intervalo del health check + caché DNS).

## Estructura y clases principales

Es un proyecto Maven multimódulo:

```
kata5/
├── pom.xml                     POM padre: módulos, dependencias comunes, JUnit
├── components-service/         Librería compartida (no se despliega)
│   ├── domain/model/           Component, ComponentType, Dimension (records)
│   ├── domain/Inventory        Catálogo en memoria
│   ├── SampleInventory         Datos de ejemplo deterministas
│   ├── adapters/JavalinServiceApi   Base de ambos servicios: /health, cabecera X-Node, registro en Consul
│   ├── adapters/ConsulRegistration  Alta y baja en la API HTTP del agente de Consul
│   └── JsonHandler, ApiException, ports/ServiceApi
├── inventory-service/          JavalinInventoryApi + GetCatalog   (GET /api/inventory/catalog)
├── pc-builder-service/         JavalinPcBuilderApi + PostEvaluate + Evaluation   (POST /api/evaluate)
├── Dockerfile                  Imagen multi-etapa; compila cualquier módulo desde la raíz (--build-arg MODULE)
├── compose.yaml                Consul, 2 réplicas de cada servicio y NGINX
├── nginx/nginx.conf            Upstreams dinámicos y rutas
├── frontend/index.html         Catálogo, configurador y visualización de qué réplica responde
└── scripts/verify.sh           Verificación automática del reparto, la baja y el alta de réplicas
```

`JavalinServiceApi` reúne todo lo que la kata exige a cada réplica: `/health`, la cabecera `X-Node` en todas las respuestas y el registro en Consul. `JavalinInventoryApi` y `JavalinPcBuilderApi` solo declaran sus endpoints.

## Comprobar el reparto, la baja y el alta de réplicas

Con el stack en marcha, `scripts/verify.sh` (bash; en Windows, Git Bash) recorre la verificación esperada de la kata y falla con un mensaje claro si algo no se cumple:

```bash
bash scripts/verify.sh
```

1. **Reparto:** 12 peticiones por ruta. Comprueba que responden al menos 2 réplicas, todas del grupo correcto, y que el cuerpo de la respuesta es idéntico en todas.
2. **Baja:** detiene una réplica de inventory y espera a que deje de recibir tráfico. Comprueba que su ruta sigue respondiendo con las réplicas sanas y que builder sigue atendido por su propio grupo.
3. **Alta:** crea una réplica nueva de inventory y espera a que empiece a recibir peticiones, sin tocar NGINX.

Los mismos pasos, a mano:

```bash
# Reparto: qué réplica respondió a cada petición
for i in $(seq 10); do curl -s -D - -o /dev/null localhost:8081/api/inventory/catalog | grep -i x-node; done | sort | uniq -c
for i in $(seq 10); do curl -s -D - -o /dev/null -X POST --data '[]' localhost:8081/api/evaluate | grep -i x-node; done | sort | uniq -c

# Baja: detener una réplica y repetir el bucle anterior
docker compose ps inventory
docker stop kata5-inventory-1

# Alta: añadir una réplica y repetir el bucle (o pulsar "Send 10 requests" en el frontend)
docker compose up -d --scale inventory=3 --no-recreate inventory

# Estado en Consul y registros SRV que consulta NGINX
curl -s 'localhost:8500/v1/health/service/inventory?passing'
docker run --rm --network kata5_default alpine sh -c "apk add -q bind-tools && dig @consul -p 8600 _inventory._tcp.service.consul SRV +short"
# 1 1 5000 ac1a0005.addr.dc1.consul.   <- una línea por réplica sana: prioridad, peso, puerto, destino
```

El frontend (http://localhost:8081) muestra lo mismo de forma visual: una barra por servicio dividida por réplica y la lista de las últimas peticiones con la réplica que respondió a cada una.

## Evidencias de verificación

Tests unitarios (`mvn test`), 13 en total:

| Módulo | Qué comprueban | Resultado |
|---|---|---|
| components-service | El catálogo es idéntico en cada arranque (mismo resultado en todas las réplicas), los nombres son únicos, toda incompatibilidad apunta a un componente existente, `/health` responde 200 y todas las respuestas llevan `X-Node` | 6/6 |
| inventory-service | El catálogo devuelve los datos de ejemplo, es igual en peticiones repetidas y lleva `X-Node: inventory-…` | 3/3 |
| pc-builder-service | Una configuración vacía cuesta 0, el total es la suma de los componentes, la misma configuración da la misma evaluación y la respuesta lleva `X-Node: builder-…` | 4/4 |

Ejecución de `scripts/verify.sh` (2026-12-07):

```
== 1. Distribution (12 requests per route)
            6 inventory-08e37aab0288
            6 inventory-4bdb4a4ff888
PASS  inventory: 2 replicas, all requests answered, same result on every replica
            6 builder-27afd45339b7
            6 builder-7d2340db8075
PASS  builder: 2 replicas, all requests answered, same result on every replica
== 2. Stopping an inventory replica
      stopped inventory-4bdb4a4ff888
      traffic moved off inventory-4bdb4a4ff888 after 2s
           12 inventory-08e37aab0288
PASS  inventory: 1 replicas, all requests answered, same result on every replica
            6 builder-27afd45339b7
            6 builder-7d2340db8075
PASS  builder: 2 replicas, all requests answered, same result on every replica
== 3. Adding a new inventory replica
      new replica receiving requests after 9s
            6 inventory-08e37aab0288
            6 inventory-f86b27aa7e82
PASS  inventory: 2 replicas, all requests answered, same result on every replica
== All checks passed
```

Interpretación de los tiempos:

- **Baja en unos 2 s:** la réplica se da de baja en Consul al recibir la señal de parada. Mientras NGINX aún la tiene en caché, `proxy_connect_timeout 1s` redirige las peticiones a la otra réplica, así que ninguna falla.
- **Alta en unos 9 s:** arranque del contenedor, primer health check en verde y caducidad de la caché DNS (`valid=5s`).

## Repeticiones de la kata

> **Pendiente:** completar tras rehacer el despliegue al menos tres veces.

| Repetición | Commits / rama | Variación introducida | Reparto, baja y alta comprobados |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

Variaciones pequeñas previstas: identificadores de réplica (variable `NODE_ID`) y puerto público (variable `PUBLIC_PORT`), sin cambiar los upstreams.

## Limitaciones conocidas

- Consul se ejecuta en modo `-dev` (un único nodo, sin persistencia). Es suficiente para la kata, pero no para producción.
- El builder no comprueba aún si las incompatibilidades afectan a componentes presentes en la configuración: devuelve las de cada componente y el frontend las clasifica.
- **Validación de entrada mínima, por decisión.** Un JSON mal formado devuelve 400, pero un JSON válido con componentes incompletos (`[{}]`, `[null]`) o con dos componentes del mismo nombre devuelve 500. No se valida más porque:
  - Los únicos clientes de `/api/evaluate` son el frontend y `scripts/verify.sh`, y los dos envían componentes tal como salen del catálogo, cada uno una sola vez. Esos casos no se dan en el sistema entregado.
  - No afecta al objetivo de la kata: NGINX no reintenta ante un 500 (`proxy_next_upstream` solo reacciona a errores de conexión y timeouts), así que una petición incorrecta ni se propaga a otras réplicas ni hace que una réplica sana parezca caída.
  - El dominio es solo el pretexto para el balanceo, y el esfuerzo se ha centrado en NGINX y Consul.

  Si la API se abriera a clientes no controlados, habría que validar los campos obligatorios de cada componente justo después de deserializar (y responder 400), y admitir componentes repetidos en la evaluación.
