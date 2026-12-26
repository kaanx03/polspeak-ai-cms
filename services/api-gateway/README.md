# api-gateway

The only entry point for the browser. It finds the services by name through the discovery server.

| | |
|---|---|
| Port | 8080 |
| Health | http://localhost:8080/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/api-gateway bootRun
```

## What it does

| Task | Behaviour |
|---|---|
| Routes | `/api/v1/...` to the service that owns the area, `/ws` to notification-service, all other pages to the frontend. `/internal` and `/actuator` of the services cannot be reached. |
| Session | Reads the token from the cookie or the `Authorization` header, checks it and passes it on as a bearer token. The cookie itself is not passed on. |
| CSRF | A change made with the session cookie needs the header `X-XSRF-TOKEN` with the value of the cookie `XSRF-TOKEN`. |
| Limits | 20 requests per second for each user or address, with bursts of 60. Above that 429 with `Retry-After`. |
| Failures | 503 if no copy of a service is running, 504 if it does not answer in time. A GET is tried again on another copy if a connection is refused. |

Without Redis it keeps working, but without limits and without the list of ended sessions.

## Settings

| Variable | Meaning | Default |
|---|---|---|
| `EUREKA_URL` | Discovery server | `http://localhost:8761/eureka` |
| `JWKS_URI` | Public key for checking tokens | from user-service |
| `REDIS_HOST`, `REDIS_PORT` | Redis | `localhost`, `6379` |
| `FRONTEND_URL` | Where pages are served from | `http://localhost:3000` |
| `ALLOWED_ORIGINS` | Pages that may open the WebSocket; notification-service checks the same list | `http://localhost:3000,http://localhost:8080` |

## Tests

```bash
./gradlew -p services/api-gateway integrationTest   # Redis through Testcontainers, needs Docker
```
