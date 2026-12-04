# fraud-guard — Servicio Backend de Prevención de Fraude

`fraud-guard` es un servicio backend **orientado a eventos** que recibe pagos, los evalúa con reglas de riesgo, publica el resultado en un bus de mensajería y ejecuta acciones sobre el usuario (aprobar, mandar a revisión o bloquear). Está construido con **Java 17 + Spring Boot 3** y sigue una separación por capas inspirada en Clean Architecture.

El objetivo del proyecto es demostrar, de forma compacta pero realista, las piezas que suele tocar un rol de backend/ML en un sistema antifraude: API versionada, idempotencia, mensajería asíncrona, reglas de negocio desacopladas, persistencia, observabilidad, tests y CI.

---

## 1. Arquitectura orientada a eventos

El flujo principal es asíncrono y se divide en tres etapas:

```
[API REST]  ──POST /api/v1/payments──►  guarda pago (PENDING)
     │
     └──► publica  "payment.received"  (PaymentReceivedEvent)
                    │
                    ▼
[Fraud Evaluator]  consume "payment.received"
     │  aplica reglas de riesgo (Strategy) → RiskScore → FraudDecision
     └──► publica  "payment.evaluated"  (PaymentEvaluatedEvent)
                    │
                    ▼
[Action Executor]  consume "payment.evaluated"
     └──► actualiza el pago, actualiza el riesgo del usuario,
          bloquea si corresponde y "notifica" (log estructurado)
```

Ventajas de este diseño:

- **Desacoplamiento**: la API no espera a que se evalúe el pago; responde `202 Accepted` de inmediato.
- **Escalabilidad**: cada etapa se puede escalar por separado (más consumidores del evaluador, por ejemplo).
- **Resiliencia**: si el evaluador cae, los eventos quedan en Kafka y se procesan al recuperarse.
- **Trazabilidad**: cada evento lleva el `paymentId` como clave, lo que facilita seguir un pago de extremo a extremo.

---

## 2. Estructura del proyecto

```
fraud-guard/
├── src/main/java/com/cristian/fraudguard/
│   ├── FraudGuardApplication.java      # Punto de entrada
│   ├── api/                            # Controllers REST (v1)
│   │   ├── PaymentController.java
│   │   ├── UserController.java
│   │   └── dto/                        # Request/Response DTOs versionados
│   ├── application/                    # Orquestación de casos de uso
│   │   └── PaymentApplicationService.java
│   ├── domain/                         # Lógica de negocio pura
│   │   ├── model/                      # Payment, User, RiskScore, FraudDecision...
│   │   ├── rules/                      # Reglas de riesgo (Strategy)
│   │   └── service/                    # FraudEvaluationService
│   ├── messaging/                      # Productores y consumidores
│   │   ├── event/                      # Eventos (records)
│   │   ├── producer/                   # PaymentEventPublisher
│   │   └── consumer/                   # Evaluator + Action Executor
│   ├── persistence/                    # JPA: entidades, repositorios, mapper
│   ├── config/                         # Kafka topics, datos de ejemplo
│   └── common/                         # Idempotencia, errores
├── src/test/java/...                   # Tests unitarios (JUnit 5)
├── src/test/resources/application.yml  # Config de test (H2)
├── monitoring/prometheus.yml           # Scrape de Actuator
├── docker-compose.yml                  # App + MySQL + Kafka + Prometheus + Grafana
├── Dockerfile                          # Multi-stage
├── .github/workflows/ci.yml            # CI: build, test, docker build
└── README.md
```

### Responsabilidad de cada capa

| Capa | Responsabilidad | Depende de |
|------|-----------------|------------|
| `domain` | Modelos y reglas de negocio. No conoce Spring, JPA ni Kafka. | Nada |
| `application` | Orquesta el caso de uso (idempotencia + persistencia + publicación). | domain, persistence, messaging |
| `api` | Expone HTTP, valida DTOs y traduce a/desde el caso de uso. | application |
| `messaging` | Publica y consume eventos. | domain, persistence |
| `persistence` | Entidades JPA, repositorios y mapeos. | domain |
| `common` | Idempotencia y manejo global de errores. | persistence |

La regla de oro: **el dominio no importa nada de infraestructura**. Eso permite testear las reglas de fraude con JUnit puro, sin levantar Spring ni una base de datos.

---

## 3. Endpoints REST (v1)

| Método | Ruta | Descripción |
|--------|------|-------------|
| `POST` | `/api/v1/payments` | Recibe un pago. Requiere header `Idempotency-Key`. |
| `GET` | `/api/v1/payments/{id}` | Consulta el estado de evaluación del pago. |
| `GET` | `/api/v1/users/{id}/risk` | Score de riesgo actual del usuario. |
| `GET` | `/actuator/health` | Health check. |
| `GET` | `/actuator/prometheus` | Métricas para Prometheus. |

### Ejemplo: crear un pago

```bash
curl -i -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: 7f3c1a2e-demo-001" \
  -d '{
        "userId": "u-001",
        "amount": 1500.00,
        "currency": "EUR",
        "country": "FR",
        "ipAddress": "203.0.113.10"
      }'
```

Respuesta `202 Accepted`:

```json
{
  "id": "0f9c2b7e-...",
  "userId": "u-001",
  "amount": 1500.00,
  "currency": "EUR",
  "country": "FR",
  "status": "PENDING",
  "createdAt": "2025-01-01T12:00:00Z",
  "message": "Pago recibido y en evaluacion"
}
```

Si repites la misma petición con el mismo `Idempotency-Key`, recibirás **la misma respuesta** y la cabecera `X-Idempotent-Replay: true`, sin crear un pago nuevo ni volver a publicar el evento.

### Ejemplo: consultar el pago y el riesgo

```bash
curl http://localhost:8080/api/v1/payments/0f9c2b7e-...
curl http://localhost:8080/api/v1/users/u-001/risk
```

Tras unos segundos (cuando el consumidor procesa el evento), el pago pasa de `PENDING` a `APPROVED`, `REVIEW` o `BLOCKED`.

---

## 4. Reglas de fraude (patrón Strategy)

Cada regla implementa la interfaz `RiskRule` y es un bean de Spring. El `FraudEvaluationService` recibe **todas** las reglas por inyección de dependencias, las ejecuta y suma sus puntuaciones.

| Regla | Condición | Puntos |
|-------|-----------|--------|
| `AmountThresholdRule` | Monto > 1000 | +40 |
| | Monto > 500 | +20 |
| `UnusualCountryRule` | País distinto a los habituales del usuario | +30 |
| `VelocityRule` | Más de 3 pagos en la ventana (60 s) | +35 |
| `BlacklistRule` | Usuario en lista negra | +100 |

La decisión se deriva del `RiskScore` total:

| Score | Nivel | Decisión |
|-------|-------|----------|
| `>= 70` | `HIGH` | `BLOCK` |
| `>= 40` | `MEDIUM` | `REVIEW` |
| `< 40` | `LOW` | `APPROVE` |

Los umbrales y la ventana de velocidad son configurables en `application.yml` (`app.risk.*`). Añadir una regla nueva es tan simple como crear una clase que implemente `RiskRule` y anotarla con `@Component`: no hay que tocar el servicio.

---

## 5. Idempotencia

La idempotencia protege contra reintentos de red y clientes que reenvían la misma petición. Funciona así:

1. El cliente envía el header `Idempotency-Key` (obligatorio).
2. Antes de procesar, se busca la clave en la tabla `idempotency_keys`.
3. Si existe, se devuelve el código y el cuerpo guardados, marcando `X-Idempotent-Replay: true`.
4. Si no existe, se crea el pago, se publica el evento y se guarda la respuesta con la clave.

La tabla `idempotency_keys` almacena `idempotency_key` (PK), `status_code`, `response_body` y `created_at`. En producción conviene añadir una política de expiración (TTL) para no crecer indefinidamente.

---

## 6. Persistencia

Se usa **MySQL 8 + Spring Data JPA**. Entidades principales:

- `payments`: id, usuario, monto, moneda, país, IP, fecha y estado (`PENDING`, `APPROVED`, `REVIEW`, `BLOCKED`).
- `users`: id, email, `blacklisted`, `risk_score` y países habituales (`user_usual_countries`).
- `idempotency_keys`: respuestas cacheadas por clave.

`ddl-auto: update` se usa para simplificar la demo. En un entorno real se recomienda **Flyway o Liquibase** para versionar el esquema.

El `DataInitializer` siembra tres usuarios de ejemplo al arrancar si la tabla está vacía:

- `u-001` — usuario normal (países ES, US).
- `u-002` — usuario en lista negra.
- `u-003` — usuario normal (países MX, US).

---

## 7. Observabilidad

- **Spring Boot Actuator** expone `health`, `info`, `metrics` y `prometheus`.
- **Micrometer** publica métricas con la etiqueta `application=fraud-guard`.
- **Prometheus** hace scrape de `/actuator/prometheus` cada 15 s (ver `monitoring/prometheus.yml`).
- **Grafana** queda disponible en `http://localhost:3000` (admin/admin) para construir dashboards.
- **Logs estructurados en JSON** mediante Logstash Logback Encoder, con soporte para `traceId` vía MDC. Cada transición relevante (evento recibido, pago evaluado, acción ejecutada) se registra con su `paymentId`.

Métricas útiles para un dashboard: latencia HTTP (`http_server_requests_seconds`), uso de JVM, pool de conexiones HikariCP y contadores propios si se añaden (`MeterRegistry`).

---

## 8. Cómo ejecutar

### Opción A: todo con Docker Compose (recomendado)

```bash
cd fraud-guard
docker compose up --build
```

Servicios disponibles:

| Servicio | URL |
|----------|-----|
| API | http://localhost:8080 |
| Health | http://localhost:8080/actuator/health |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 |

Para detener y limpiar:

```bash
docker compose down -v
```

### Opción B: en local

Necesitas JDK 17, Maven, MySQL y Kafka en marcha. Ajusta las variables de entorno:

```bash
export DB_URL="jdbc:mysql://localhost:3306/fraudguard?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USER=fraud
export DB_PASSWORD=fraud
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092

mvn spring-boot:run
```

También puedes levantar solo la infraestructura con Docker y ejecutar la app desde el IDE:

```bash
docker compose up -d mysql kafka
mvn spring-boot:run
```

---

## 9. Tests

```bash
mvn test
```

Incluye tests unitarios con **JUnit 5 + AssertJ** sobre la lógica de dominio:

- `AmountThresholdRuleTest`: verifica los umbrales de monto.
- `FraudEvaluationServiceTest`: verifica la agregación de reglas y las decisiones `APPROVE`, `REVIEW` y `BLOCK`.

La configuración de test usa **H2 en memoria** (`src/test/resources/application.yml`). El `pom.xml` incluye además las dependencias de **Testcontainers** (MySQL) para ampliar la suite con tests de integración reales sin cambiar el código de producción.

---

## 10. Integración continua

`.github/workflows/ci.yml` define dos jobs:

1. **build-test**: configura JDK 17, ejecuta `mvn -B verify` y publica los reportes de Surefire.
2. **docker**: construye la imagen Docker (solo si el job anterior pasa).

---

## 11. Decisiones de diseño

- **Eventos como `record` + JSON**: se serializan con Jackson y viajan como `String` en Kafka. Es simple, legible y evita problemas de cabeceras de tipo entre productor y consumidor.
- **Un solo grupo de consumidores**: ambos listeners comparten `group-id`, pero escuchan topics distintos; cada uno mantiene su propio offset.
- **Evaluación asíncrona**: la API responde `202` y el cliente consulta el estado. Esto refleja cómo funcionan los sistemas antifraude reales, donde la decisión puede tardar.
- **Reglas como beans**: el patrón Strategy con inyección de una `List<RiskRule>` permite añadir o quitar reglas sin modificar el servicio.
- **Dominio aislado**: los tests de reglas no necesitan Spring, lo que los hace rápidos y estables.

---

## 12. Posibles mejoras

- Versionar el esquema con Flyway y añadir índices (`user_id`, `created_at`).
- Reintentos y **dead-letter topic** para eventos que fallan.
- Métricas de negocio propias: pagos aprobados/bloqueados por hora, score medio.
- Autenticación con Spring Security (API key o JWT) y rate limiting.
- Tests de integración con Testcontainers para MySQL y Kafka.
- Trazabilidad distribuida con Micrometer Tracing + OpenTelemetry.

---

## 13. Stack

Java 17 · Spring Boot 3.2 · Spring Web · Spring Data JPA · Spring Kafka · Bean Validation · Actuator + Micrometer · MySQL 8 · Apache Kafka · JUnit 5 · AssertJ · Testcontainers · Docker · Prometheus · Grafana · GitHub Actions.
