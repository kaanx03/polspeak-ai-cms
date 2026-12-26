# notification-service

Notifications and messages, delivered live to the browser. The API is described in [openapi.yaml](contracts/openapi.yaml), events in [service communication](../../docs/architecture/service-communication.md).

| | |
|---|---|
| Port | 8084 |
| Health | http://localhost:8084/actuator/health |
| Live delivery | ws://localhost:8084/ws |
| Database | PostgreSQL, schema `notification` |
| Kafka | Reads the events of all services, writes `polspeak.conversation-events` |

## Run it

From the root of the repository:

```bash
infra/create-env.sh                        # once: creates .env with random secrets
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait postgres kafka
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/notification-service bootRun
```

The key for checking tokens comes from user-service.

**Without Docker**, the profile `lab` uses an H2 database in memory. It receives no events, so nothing new appears.

```bash
./gradlew -p services/notification-service bootRun --args='--spring.profiles.active=lab'
```

## Live delivery

`/ws` needs a token like every request; through the gateway, the browser sends its session cookie. The page must have an allowed origin. Each new item arrives as `{"kind": "notification" | "message", "body": {...}}`. The connection is closed when the token expires, and a user can keep five open. Whatever was missed can be read through the API.

## Try it

The requests with checks and error cases are in the [Bruno collection](../../bruno/notification-service). Set `teacher_token`, `student_token` and `student_id`, the id of a student of that teacher who has that login.

## Settings

| Variable | Meaning |
|---|---|
| `NOTIFICATION_DB_PASSWORD` | Password of the database user `notification` |
| `KAFKA_BOOTSTRAP_SERVERS` | Address of Kafka |
| `JWKS_URI` | Public key of user-service |
| `ALLOWED_ORIGINS` | Pages that may open the WebSocket |

## Tests

```bash
./gradlew publishContracts                                   # once: examples of the events of other services
./gradlew -p services/notification-service test              # H2, nothing else needed
./gradlew -p services/notification-service integrationTest   # PostgreSQL and Kafka through Testcontainers
```
