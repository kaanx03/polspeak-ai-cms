# user-service

Accounts, sign-in, roles, tokens and invite codes. The API is described in [openapi.yaml](contracts/openapi.yaml), sign-in and limits in [security](../../docs/architecture/security.md).

| | |
|---|---|
| Port | 8081 |
| Health | http://localhost:8081/actuator/health |
| Public key for checking tokens | http://localhost:8081/.well-known/jwks.json |
| Database | PostgreSQL, schema `users` |
| Kafka | Sends `user.registered`, deletes the login after `learner.deleted` |
| Redis | Ended sessions and limits on failed sign-ins |

## Run it

From the root of the repository:

```bash
infra/create-env.sh                        # once: creates .env with random secrets
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait postgres redis kafka
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/user-service bootRun
```

The first start creates the administrator from `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env`.

**Without Docker and .env**, the profile `lab` uses an H2 database in memory. Its administrator is `admin@polspeak.local` with the password `lab-admin-password`.

```bash
./gradlew -p services/user-service bootRun --args='--spring.profiles.active=lab'
```

## Try it

The commands below fit the profile `lab`.

```bash
API=http://localhost:8081/api/v1
JSON='Content-Type: application/json'

# Sign in, then use the token as a bearer token. Browsers do this through the gateway.
TOKEN=$(curl -s -D - -o /dev/null -X POST $API/auth/login -H "$JSON" \
  -d '{"email": "admin@polspeak.local", "password": "lab-admin-password"}' |
  sed -n 's/.*POLSPEAK_SESSION=\([^;]*\).*/\1/p')
curl $API/auth/me -H "Authorization: Bearer $TOKEN"

# Create, list, change and delete a user
curl -X POST $API/users -H "Authorization: Bearer $TOKEN" -H "$JSON" \
  -d '{"email": "anna@example.org", "password": "a long password", "display_name": "Anna", "role": "TEACHER"}'
curl "$API/users?role=TEACHER" -H "Authorization: Bearer $TOKEN"
curl -X PATCH $API/users/<id> -H "Authorization: Bearer $TOKEN" -H "$JSON" -d '{"display_name": "Anna Maria"}'
curl -X DELETE $API/users/<id> -H "Authorization: Bearer $TOKEN"
```

The same requests, with checks and error cases, are in the [Bruno collection](../../bruno/user-service). From the folder `bruno`, with the values of `.env` in the environment:

```bash
set -a; . ../.env; set +a
bru run user-service --env local --disable-cookies                                          # through the gateway
bru run user-service --env local --disable-cookies --env-var gateway=http://localhost:8081  # without it
```

## Settings

| Variable | Meaning |
|---|---|
| `USER_DB_PASSWORD` | Password of the database user `users` |
| `JWT_PRIVATE_KEY` | RSA key that signs tokens: PKCS #8, Base64, one line |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | The first administrator |
| `CLASSROOM_SERVICE_SECRET`, `AI_SERVICE_SECRET` | Secrets of the service accounts |
| `DEMO_DATA`, `DEMO_PASSWORD` | `true` adds the teacher `teacher@polspeak.local` |
| `KAFKA_BOOTSTRAP_SERVERS` | Address of Kafka |
| `SECURE_COOKIE` | `true` where the site is served over HTTPS |

## Tests

```bash
./gradlew -p services/user-service test              # H2, nothing else needed
./gradlew -p services/user-service contractTest      # events as listeners expect them
./gradlew -p services/user-service integrationTest   # PostgreSQL and Redis through Testcontainers
```
