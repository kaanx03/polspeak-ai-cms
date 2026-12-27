# Backend structure

How the repository, the services and their contracts are organised, and how a new feature is designed and built.

## Repository

> Every service folder must still work if it is moved to its own repository.

A service therefore uses only what another service *publishes*, never its folders or classes. See [ADR 0002](../adr/0002-monorepo-with-independent-services.md).

```
polspeak-ai-cms/
├── settings.gradle.kts         joins the separate builds
├── gradlew
├── gradle/
│   ├── libs.versions.toml      library versions in one place
│   └── build-logic/            shared build rules: Java version, formatting, analysis, tests
├── compose.yaml                the whole system in containers
├── compose.dev.yaml            opens the databases to services outside Docker
├── .env.example                list of settings; infra/create-env.sh fills in the secrets
├── services/
│   ├── Dockerfile              builds the image of each service
│   ├── discovery-server/
│   ├── api-gateway/
│   ├── user-service/
│   ├── content-service/
│   ├── classroom-service/
│   ├── notification-service/
│   └── ai-service/
├── libs/
│   ├── common-web/             error format, tokens, request ids, calls to other services
│   ├── common-events/          event envelope, outbox, "already handled" check
│   └── common-telemetry/       traces, metrics and logs with OpenTelemetry, part of every service
├── bruno/                      API requests, one folder per service
├── infra/                      starts the system, creates .env, and one database schema and user per service
├── tools/level-estimator/      fits and measures the level estimate
├── frontend/
└── docs/
```

| Shared between services | Allowed | How |
|---|---|---|
| API contracts and stubs | Yes | Published by the service that owns them |
| Small technical code | Yes | A library with its own version |
| Build rules and library versions | Yes | `gradle/`. A service that moves out takes a copy. |
| Business classes, such as `Lesson` | No | Each service has its own |
| Database tables | No | Through the API or events |
| Generated clients | No | Each caller generates its own |

"Publishing" means the local Maven repository (`~/.m2`), so no server is needed.

## Inside a service folder

```
content-service/
├── build.gradle.kts, settings.gradle.kts
├── README.md                   port, settings, how to run it alone
├── contracts/
│   ├── openapi.yaml            the full REST API
│   ├── http/<caller>/          examples that a calling service relies on
│   └── events/<listener>/      examples of the events it sends
└── src/
    ├── main/java/com/polspeak/content/
    ├── main/resources/application.yml, db/migration/
    ├── test/                   unit tests
    ├── integrationTest/        with a real database, Kafka and Redis
    └── contractTest/           base classes for generated contract tests
```

## Code structure

content, classroom and ai follow domain-driven design. user and notification use simple layers. See [ADR 0010](../adr/0010-domain-driven-design-where-it-pays.md).

**Domain-driven services** are grouped by area first and by layer second:

```
com.polspeak.content/
├── lesson/
│   ├── api/                    delegates behind the generated controllers
│   ├── application/            one class per use case, e.g. PublishLessonUseCase
│   ├── domain/                 rules in plain Java: Lesson, LessonStatus, LessonRepository
│   └── infrastructure/         database, messaging, calls to other services
├── curriculum/
├── media/
├── search/
└── access/
```

```
api ──► application ──► domain ◄── infrastructure
```

- `domain` knows nothing about HTTP, Kafka or Redis. An ArchUnit test checks the direction of the dependencies.
- A rule lives in the object it protects: `lesson.publish()` refuses an incomplete lesson.
- Domain classes carry their database annotations. A second set of persistence classes would double the mapping code for little gain.

**Simple services** are grouped by area, with delegate, service, repository and entity side by side:

```
com.polspeak.user/
├── account/                    UserDelegate, UserService, UserRepository, User
└── authentication/             AuthenticationDelegate, TokenService
```

## API rules

`openapi.yaml` is written first. The controllers, their delegate interfaces and the clients are generated from it during the build and are not committed. A service implements the delegates and has no controllers of its own. See [ADR 0004](../adr/0004-api-first-with-openapi.md).

| Topic | Rule |
|---|---|
| Address | `/api/v1/...`, plural nouns |
| Field names | `snake_case` |
| Errors | Problem details (RFC 9457) with a readable message, and the module or field at fault |
| Partial update | `PATCH`. A field that is not sent stays as it is, and a field sent as `null` is cleared. |
| Outdated save | 409 |
| Invalid content | 400 for a malformed request, 422 for content that breaks a rule |
| Long work | 202 and an address where the progress can be read |

### Addresses the frontend expects

The data shapes are in `frontend/src/lib/api/`, one file per area.

| Service | Paths below `/api/v1` |
|---|---|
| user | `/auth/login`, `/auth/logout`, `/auth/logout-all`, `/auth/password`, `/auth/me`, `/users/me` |
| content | `/curriculum/topics`, `/lessons`, `/lessons/order`, `/media/files`, `/media/files/{id}`, `/media/files/{id}/lessons`, `/media/folders` |
| classroom | `/students`, `/students/by-user/{userId}`, `/students/{id}/account`, `/groups`, `/schedule/lessons`, `/lesson-history`, `/homework`, `/homework/{id}/submission`, `/homework/{id}/grade`, `/assignments` |
| notification | `/messages`, `/messages/latest`, `/messages/read`, `/messages/unread-counts`, `/messages/unread-count` |

New addresses:

| Service | Paths |
|---|---|
| user | `/auth/register`, `/users` and `/invite-codes` (administrator) |
| content | `/lessons/{id}/versions`, `/lessons/{id}/archive` and `/restore`, `/curriculum/topics/next` and `/without-lesson`, `/search` |
| notification | `/notifications`, and `/ws` for live delivery |
| ai | `/ai/generations`, `/ai/blocks`, `/ai/rewrite`, `/ai/level-estimate`, `/ai/usage` |

## Contract tests

See [ADR 0005](../adr/0005-contract-tests-between-services.md). Example: ai-service reads a topic from content-service.

1. An example request and answer is added to `content-service/contracts/http/ai-service/`.
2. A test generated from it runs against content-service.
3. content-service publishes its `openapi.yaml` and stubs to the local Maven repository (`./gradlew publishContracts`).
4. ai-service generates its client from the published contract.
5. The test of ai-service calls the stub with that client.

If content-service renames a field, step 2 fails there before a caller breaks. Events are covered in the same way: `user-service/contracts/events/notification-service/` holds an example of `user.registered`, and notification-service handles exactly this example in its test.

The stubs use the Jetty version of Spring Boot: a service that starts them adds the platform `jetty-ee10-bom` to its tests.

## Configuration

Each layer overrides the one above.

| Layer | Where | Holds |
|---|---|---|
| Defaults | `application.yml` | Values for running on any computer, such as `localhost` |
| Environment | `compose.yaml` | Addresses inside Docker |
| Secrets | `.env`, not committed | Passwords, signing key, AI key |

Settings are checked at start-up, and a missing one stops the service with a clear message.

## Running it locally

| Way | In Docker | Outside Docker | For |
|---|---|---|---|
| Infrastructure only | PostgreSQL, Redis, Kafka | Services started from the IDE | Writing code |
| Everything | All parts | Only the browser | Checking the full path, demos |

`infra/start.sh` starts everything. For the infrastructure only, `compose.dev.yaml` opens the ports of the databases:

```bash
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait postgres redis kafka
```

Both ways use the same database. Uploaded files are separate: in Docker they are on the volume `content-files`, outside in the folder of content-service.

The two are not mixed. On macOS and Windows, a service outside Docker cannot reach the container addresses that the discovery server hands out.

## Containers

| Topic | Choice |
|---|---|
| Image of a service | `services/Dockerfile`, one file for all, because the images differ only in the name of the service. The first stage builds all jars once, and Docker reuses it. A service that moves out takes a copy. |
| Content | A Java runtime on Alpine Linux, with libraries and own code in separate layers |
| Rights | A user without root rights, no Linux capabilities, no way to gain more rights |
| Network | Only the gateway publishes a port, on this computer only. The parts find each other by name in the network of Compose. |
| Order | A part starts when the parts it needs report healthy |
| Memory | Every container has a limit, and the Java heap is 45% of it |
| Secrets | Each container gets only the passwords it uses |

## Tests

| Kind | Tool | Checks |
|---|---|---|
| Unit | JUnit | Rules in `domain`, without Spring or a database |
| Property | JUnit | Algorithms, each rule with 1,000 random inputs. The number of the repetition is the seed, so a failure can be repeated |
| Contract | Stubborn Contract | That services agree with each other |
| Integration | Testcontainers | One service with a real PostgreSQL, Kafka or Redis |
| Failure | WireMock | Slow or failing neighbours and AI provider |
| Structure | ArchUnit | Dependency rules |
| API | Bruno | Each service, and full paths through the gateway |
| Browser | Playwright | Main journeys and accessibility |

## Libraries

**All business services:** Spring Web MVC, Validation, Security, Data JPA, Flyway, Kafka, Eureka client, Actuator.

| Part | Adds |
|---|---|
| api-gateway | Spring Cloud Gateway, Redis, Resilience4j. No database and no Kafka. |
| user | Redis, token signing |
| content | Redis, Apache Tika for file types |
| classroom | Resilience4j, ShedLock for timed jobs |
| notification | WebSocket |
| ai | Spring AI, Redis, Resilience4j |

Services use blocking code on virtual threads. Only the gateway is reactive. The [algorithms](algorithms.md) of this project use no library.

## Designing a feature

1. Name the use case. Add it if it is missing.
2. Decide which service owns the data.
3. Decide how other services take part: direct call or event.
4. Write or change the contract, then its examples.
5. Build it from the domain outwards, with tests.
6. Add its requests to Bruno.
7. Record a decision if it shapes more than this feature.
