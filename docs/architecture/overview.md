# Architecture overview

The structure of PolSpeak: its parts, their responsibilities and the ideas behind them. The reasons for the larger choices are in the [decision records](../adr/README.md).

| Page | Covers |
|---|---|
| [Domain model](domain-model.md) | Terms, main objects, states and who owns which data |
| [Service communication](service-communication.md) | Direct calls, events, and what happens on failure |
| [AI generation](ai-generation.md) | From a request to a checked draft |
| [Algorithms](algorithms.md) | The algorithms written in this project |
| [Security](security.md) | Sign-in, permissions, limits, privacy |
| [Backend structure](backend-structure.md) | Folders, code structure, contracts, configuration, tests |

## The system and its surroundings

```mermaid
flowchart LR
  T([Teacher]) --> P[PolSpeak]
  S([Student]) --> P
  A([Administrator]) --> P
  P --> L[AI provider]
```

The AI provider is the only outside system. PolSpeak works without it, apart from generating new content.

## The parts

```mermaid
flowchart TB
  B([Browser]) -->|REST, WebSocket| G[api-gateway :8080]
  G --> F[frontend :3000]
  G --> U[user-service :8081]
  G --> C[content-service :8082]
  G --> R[classroom-service :8083]
  G --> N[notification-service :8084]
  G --> I[ai-service :8085]
  I --> L[AI provider]
  R -->|REST| U
  R -->|REST| C
  I -->|REST| C
  U & C & R & I & N <-->|events| K[[Kafka]]
```

All services also use PostgreSQL, register with the discovery server and, where needed, share short-lived data in Redis. These are left out of the diagram to keep it readable.

| Part | Responsibility |
|---|---|
| **api-gateway** | The only entry point. Routes requests, checks the session, limits request rates, answers in a readable way when a service is down, serves the frontend. |
| **discovery-server** (:8761) | Knows which copies of which service are running (Eureka) |
| **user-service** | Accounts, sign-in, roles, tokens, invite codes |
| **content-service** | Curriculum, lessons, versions, publishing, search, files, and who may open which lesson |
| **classroom-service** | Students, groups, schedule, lesson history, homework, lesson assignments |
| **notification-service** | Notifications, teacher–student messages, live delivery to the browser |
| **ai-service** | Generation requests, AI provider, quality checks, usage budget |
| **PostgreSQL** | One database, with a separate schema and user for each service |
| **Kafka** | Events between services and the queue of generation requests |
| **Redis** | Cache, rate limits, AI budget and ended sessions, shared by all copies of a service |

## Technology

| Area | Choice |
|---|---|
| Backend | Java 25, Spring Boot 4.2, Spring Cloud 2026.0, Spring AI 2.1, Gradle 9 |
| Data | PostgreSQL 18, Flyway, Redis 8 |
| Messaging | Kafka 4.4 |
| Contracts | OpenAPI, Stubborn Contract |
| Frontend | Next.js 16, React 19, TypeScript, Tailwind CSS 4 |
| Running it | Docker Compose |

## Design principles

1. **A service owns its area completely.** Its data, rules and contracts live in one place, and no other service touches its tables.
2. **Contract before code.** An API is described first, and both sides are generated from that description.
3. **Ask only when the answer is needed.** Everything else is an event, so one failing service does not stop the others.
4. **Work is never lost.** A change and its event are saved together, and a repeated event has no second effect.
5. **AI proposes, a teacher decides.** Generated content is checked automatically and published only by a person.
6. **Replaceable outside parts.** The AI provider and the file storage sit behind interfaces that the project owns.
7. **Copies are normal.** A service keeps no state that a second copy would miss.
8. **Structure where it pays.** Services with many rules get a rich model, and simple ones stay simple.

## Observability

Every service can send traces, metrics and logs with OpenTelemetry, set up once in `libs/common-telemetry`. It is off unless `TELEMETRY` is true, so that the normal system needs no extra memory. An event is sent later than the request that caused it, so the outbox stores the trace with the event, and the listeners continue the same trace.

## Scaling

Each business service can run in several copies. The gateway and the services find the copies through the discovery server and spread requests across them.

| State that could break with several copies | How it is handled |
|---|---|
| Cache, rate limits, budget, ended sessions | Kept in Redis |
| Search index in memory | Every copy receives all lesson events and keeps a full index |
| Generation requests | A Kafka consumer group gives each request to one copy |
| Timed jobs, such as homework reminders | A database lock lets one copy run the job |
| WebSocket connections | Every copy receives the event and delivers it to the browsers connected to it |
| Uploaded files | On a volume shared by all copies |
