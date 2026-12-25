# Architecture

```
                         ┌──────────── api-gateway (:8080) — single origin ────────────┐
Browser ───────────────  │ /            → frontend (Next.js :3000)                     │
 (dev: next dev :3000,   │ /api/v1/**   → services (lb://)   JWT (cookie → Bearer),     │
  /api rewritten to      │ /ws          → notification (lb:ws://)  CSRF, rate limit,     │
  the gateway)           │                                    circuit breaker           │
                         └─────────────────────────────────────────────────────────────┘
 user (:8081) · content (:8082, Caffeine) · ai (:8083 → Claude API) · search (:8084)
 media (:8085 → volume) · classroom (:8086) · notification (:8087, WebSocket/STOMP)
 discovery-server (:8761) · config-server (:8888) · PostgreSQL 17 (one database, one schema per service)
 Kafka (KRaft; one topic per event type)
 ops profile (127.0.0.1 only): Eureka 8761, Zipkin 9411, Prometheus 9090, Grafana 3001
```

**Stack:** Java 21, Spring Boot 4.x with Spring Cloud 2025.1.x (Oakwood), Maven multi-module; PostgreSQL 17 with Flyway; Kafka (KRaft); Next.js 16 frontend.

| Service | Responsibility | Lab |
|---|---|---|
| discovery-server | Eureka registry | 3 |
| config-server | Central configuration from `config-repo/` (bind-mounted), with live refresh through Spring Cloud Bus | 7 |
| api-gateway | Single entry point (also serves the frontend), JWT validation, CSRF, rate limiting, CORS (development only), circuit-breaker fallbacks, WebSocket routing, API versioning | 4, 8, 9, 12, 15 |
| user-service | Registration, accounts (TEACHER / STUDENT / ADMIN), login/logout/me, password change, RS256 JWT + JWKS, service-account tokens, optional TOTP | 1, 8, 17 |
| content-service | **"Products" analogue:** curriculum (with the prerequisite DAG), lessons and immutable versions, search by attributes (level, topic, status), diff, publishing workflow, lesson access grants | 2 |
| ai-service | Generation jobs, prompts, the Claude client, quality gate, RAG context, token budget | 5, 9, 11 |
| search-service | BM25 inverted index, similar-content retrieval, MinHash near-duplicate detection | 11 |
| media-service | Library folders and files, blob storage on a volume, range downloads, signed links | 5, 17 |
| classroom-service | **"Orders" analogue** (assignment is order placement; submission and grading are order tracking): students, groups, schedule, lesson history, homework, lesson assignments, progress | 5 |
| notification-service | Notifications from events, teacher–student messaging, real-time delivery over WebSocket/STOMP, optional live-lesson channel | 5 |

**Authentication.**

- user-service issues an RS256 JWT in an httpOnly, `SameSite=Strict` cookie.
- The gateway validates it with a custom cookie converter, because Spring Security reads only the `Authorization` header by default. It then relays the token to the services as `Authorization: Bearer`.
- The services are resource servers and validate the token through JWKS. They take identity from the token, never from headers injected by the gateway.
- CSRF protection combines `SameSite=Strict` with a double-submit token (`XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header) on non-GET requests. The frontend client already sends the header.
- Background workers that act without a user request, such as the AI worker, use service-account tokens (`ROLE_SERVICE`). The gateway never routes `/internal/**` endpoints.

**Data.**

- One PostgreSQL container with a single database and one schema per service (`users`, `content`, `classroom`, and so on). Each service has its own least-privilege user, restricted to its schema, and owns its Flyway migrations and `default-schema`.
- No cross-schema joins or foreign keys. Services refer to each other only by ID and fetch data through the API or events.
- Every content and classroom entity carries an `ownerId` (the teacher), which removes the original single-teacher assumption.
- Seed data is loaded through `R__demo_seed.sql` or `@Profile("demo")` loaders.

**Events.**

- One Kafka topic per event type (key = aggregate id, to keep order per entity), with the envelope `{eventId, type, version, occurredAt, producer, payload}`.
- user-, content- and classroom-service use a **mandatory transactional outbox**. The relay uses `SELECT … FOR UPDATE SKIP LOCKED` and Kafka producer acks (`acks=all`, idempotent producer).
- Every consumer has a dead-letter topic (`<topic>.DLT`) and exponential retry, and consumers are idempotent (`processed_events`).

| Event | Producer → consumers |
|---|---|
| `user.registered` | user → notification (console log + welcome notification) |
| `generation.requested` | ai → ai workers (competing consumers) |
| `generation.completed` / `.failed` | ai → content (creates the AI draft version), notification |
| `lesson.draft-created`, `lesson.published` / `.updated` / `.archived` | content → search (one consumer group per instance), notification, other content instances (cache invalidation) |
| `lesson.assigned` / `.unassigned` | classroom → content (access grant), notification |
| `homework.assigned` / `.submitted` / `.graded` / `.due-soon` | classroom → notification |
| `schedule.lesson-created` / `.cancelled` | classroom → notification |
| `learner.deleted` | classroom → user (close the account), notification, media |

## AI generation

This design is implemented in Step 11 and extended in Steps 13 and 14.

**Flow.**

1. The teacher chooses a topic, level, module mix, length and an optional note.
2. `POST /api/v1/ai/generations` returns `202 Accepted` with a job id and queues `generation.requested`.
3. A worker loads the topic (content-service) and similar lessons (search-service, A1 + A8).
4. The worker calls the model, runs the quality gate and publishes `generation.completed`.
5. content-service creates an AI draft version, idempotent by job id.
6. The teacher is notified and opens the draft in the lesson editor.

**Model call.**

- The model is `claude-opus-5-5`, called through the official `com.anthropic:anthropic-java` SDK, and only inside ai-service. Adaptive thinking is used, and `effort` comes from configuration: `high` for full lessons, `low` for small blocks.
- Structured output comes through `.outputConfig(GeneratedLesson.class)`. The stable system prompt pins "target language: English (EFL)" and uses prompt caching.
- The `refusal` and `max_tokens` stop reasons are handled explicitly. Server-side refusal fallback (beta `server-side-fallback-2026-07-01`, `fallbacks: "default"`) is enabled if the Java SDK supports it together with structured outputs. Otherwise a refusal counts as a job failure.
- The model, tokens and cost are recorded for each job. A deterministic `MockLlmClient` is the default provider.

**Generated module types.**

- Only the 8 text-based types are generated: `section`, `text`, `fillblank`, `quiz`, `matching` (word–definition), `truefalse`, `inlinechoice` and `vocabulary`.
- Media and embed types are never generated, so no URLs are invented.
- A `ModuleMapper` converts the flat schema (shaped for structured outputs) into the editor's lesson-module JSON (content model v2, Step 8).

**Quality gate.**

- Type-specific validators:
  - the number of `{{n}}` blanks equals the number of answers
  - a quiz has exactly one correct option, and no option is repeated
  - every correct answer appears among the options
  - vocabulary is not duplicated
- The A3 level check, which also rejects output with a high out-of-vocabulary rate (non-English output).
- The A2 near-duplicate check, plus scrubbing of HTML and URLs.
- On failure, deterministic repair runs first. Then come up to two retries with the validator feedback, and finally the job becomes `FAILED` with a stored report.

**In-editor actions.** These produce mini-markdown only, never HTML:

- "Add exercise from this text"
- "Regenerate / easier / harder"
- "Simplify to level X"

**Optional:**

- "Suggest topics", with batch generation per topic (Message Batches API).
- Image-choice distractors for teacher-uploaded images.
- "Practice homework from this lesson".
