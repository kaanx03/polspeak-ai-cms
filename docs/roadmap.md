# Roadmap

The order in which PolSpeak is built, and what each step contributes to the two courses. What the system must do is in [product](product/concept.md), how it is designed in [architecture](architecture/overview.md), and what the courses ask for in [course requirements](courses/course-requirements.md).

**Conventions**

- Steps follow each other. A step starts when the previous one meets its *Done when*.
- There are no dates. **W1–W15** and **M1–M6** are the workshops and milestones of the IT Project, and **Lab n** is concept *n* of the microservices lab.
- `[x]` is done, `[ ]` is open, and *(optional)* marks work beyond the requirements.

## Progress

| Track | Status | Next |
|---|---|---|
| Phase A: preparation (Steps 0–2) | ✅ done | |
| Phase B: definition and design (Steps 3–5) | ✅ done | |
| Lab, required concepts 1–6 | ✅ 6 of 6 | |
| Lab, voluntary concepts 7–17 | 2 of 11 (8 and 11), parts of 9, 13 and 17 | Steps 20–26 |
| IT Project, evidence for W1–W15 | 8 of 15 | W7 and W9 |
| Reports, API collection, presentations | 0 of 5 | Written along the way, finished in Step 27 |

## Current state

| Area | Today |
|---|---|
| Frontend | All teacher and student pages exist, see [screens](product/screens.md). They work with the services through the gateway, with types generated from the OpenAPI files. |
| Backend | user-service, content-service (curriculum, lessons with versions, files and search), classroom-service, notification-service and ai-service work through the gateway. Lessons are generated with the fake provider. The adapter for OpenRouter is tested with simulated answers only. |
| Infrastructure | All services, the frontend, PostgreSQL, Redis and Kafka in Docker Compose, started with one command. Only the gateway publishes a port. |
| CI | Runs for every pull request. Builds and tests the libraries, every service and the frontend, scans for secrets, starts the whole system from a clean clone and runs the browser tests against it. |
| Tests | Unit tests of the libraries, example and property tests of the algorithms A1–A9, start-up test of each service, tests of the gateway with Redis, API tests of user-service on H2 and on PostgreSQL with Redis, of content-service on PostgreSQL with Redis, of classroom-service on PostgreSQL, of ai-service on PostgreSQL with Redis, and of notification-service on H2 and on PostgreSQL with Kafka. Contract tests cover the direct calls to user-service and content-service and the events `user.registered`, `homework.assigned`, `homework.deleted`, `learner.deleted` and `generation.completed`. Type check, lint and build of the frontend pass. Playwright tests cover the main path, search, versions, topic order, AI errors, files, messages, homework and the schedule against the running system. |

## Phase A: Preparation ✅

- [x] **Step 0:** new repository without the history of the original application
- [x] **Step 1:** personal data removed, PolSpeak name and logo, English only
- [x] **Step 2:** external vendors removed, one API client layer in the frontend, dependencies updated

## Phase B: Definition and design (M1–M2)

### Step 3: Concept and requirements ✅

IT: W1, W2

- [x] [Concept](product/concept.md), [functional](product/functional-requirements.md) and [non-functional requirements](product/non-functional-requirements.md), acceptance criteria
- [x] [User journeys](product/user-journeys.md), [use cases](product/use-cases.md) and [screens](product/screens.md)

### Step 4: Algorithm note ✅

IT: W3, algorithms

- [x] [Algorithms](architecture/algorithms.md): data structures, cost, a worked example and test cases for each algorithm
- [x] Data sets for level estimation with their licences, the split between training and test data, and first weights ([`tools/level-estimator`](../tools/level-estimator/README.md))

### Step 5: Architecture and decisions ✅

IT: W4, system design, technologies · Lab: report

- [x] [Architecture](architecture/overview.md) with diagrams, events, failure cases and security
- [x] [Decision records](adr/README.md) for the technology choices

## Phase C: Skeleton and first services (M3)

### Step 6: Skeleton ✅

IT: W5, code quality · Lab: 6 (first part), 13

- [x] Gradle builds, the seven service folders and both libraries, see [backend structure](architecture/backend-structure.md)
- [x] `compose.yaml` with PostgreSQL, Redis and Kafka, with health checks
- [x] CI: build and tests for each service, formatting and static analysis, frontend checks, scan for secrets

*Done when* one command starts the infrastructure, an empty service reports healthy, and CI is green.

### Step 7: user-service ✅

Lab: 1, 8, 17

*Lab 1 asks for* a REST service with create, read, update and delete for a "User", built in layers, on H2.

- [x] `openapi.yaml`, then accounts with roles and status, managed by an administrator
- [x] Registration with an invite code, sign-in, sign-out, sign-out on all devices, password change
- [x] RS256 tokens in a cookie and the public key address
- [x] Limits on failed sign-ins (A9)
- [x] H2 in the profile for the lab, PostgreSQL otherwise
- [x] Bruno requests with checks, including error cases; curl examples in the README

*Done when* registering, signing in and `/auth/me` work from Bruno, and a wrong role gets 403.

### Step 8: content-service ✅

Lab: 2 · IT: functional completeness

*Lab 2 asks for* a second service on PostgreSQL, MySQL or MongoDB, and optionally a Redis or Caffeine cache.

- [x] Curriculum topics and lessons, filters by level, topic and status, manual order, publish and unpublish
- [x] Content model with explicit blanks and allowed embed addresses, and validation for all 19 module types
- [x] An outdated save gets 409
- [x] Redis cache for lessons and curriculum, tests for hits and for removal after an update
- [x] Seed data: a curriculum from A1 to C2 and several sample lessons

*Done when* data survives a restart, and cache hits and misses show up in the metrics.

### Step 9: Discovery and gateway ✅

Lab: 3, 4, 8

- [x] Eureka, with every service registered
- [x] Gateway routes for all paths in [backend structure](architecture/backend-structure.md#api-rules), found by service name
- [x] Session check, CSRF protection, request limits, request ids, readable answer when a service is down
- [x] `X-Instance-Id` response header that shows which copy answered

*Done when* everything is reachable through port 8080 only, and Eureka shows every service as UP.

### Step 10: Events and notification-service ✅

Lab: 5, 11 · IT: W8

*Lab 5 asks for* a notification service connected to the user and order services, which prints each event.

- [x] Outbox and "already handled" check in `common-events`, dead-letter topics
- [x] `user.registered` creates a welcome notification and a console line, with the first event contract
- [x] List notifications, mark as read, live delivery over WebSocket

*Done when* registering a user creates a notification, a broken event ends in the dead-letter topic, and an event survives a Kafka restart.

### Step 11: ai-service

Lab: 9 (first part), 11 · IT: W6, W7, A3, A7, innovation

- [x] `LessonModel` with the fake provider
- [ ] One real provider: the adapter for OpenRouter works with simulated answers, a lesson from a real model is still missing
- [x] Generation jobs through the queue, structured output for the eight text-based module types
- [x] Quality gate with structure and level checks, repair and up to three attempts
- [x] Budget, job limit, cost log, timeout, circuit breaker
- [x] First contract with a generated client: ai → content
- [x] Editor actions: exercise from a text, easier, harder, simplify

*Done when* a generated draft is saved in content-service and its teacher is notified, and AC-1 to AC-5 pass through the API.

### Step 12: classroom-service ✅

Lab: 5 (orders) · IT: A6, functional completeness

- [x] Students, groups, topics covered, creating a login through user-service
- [x] Assigning and withdrawing lessons, with the access copy in content-service
- [x] Homework: assign, hand in, withdraw, grade, reminder before the due date
- [x] Schedule: single and weekly lessons, warning about overlaps, lesson history
- [x] Deleting a student in all services
- [ ] *(optional)* Lesson rating

*Done when* assigning homework notifies the student, another student's homework cannot be opened, and AC-6 passes through the API.

## Phase D: Integrated system (M4)

### Step 13: Frontend connection ✅

IT: W6, code quality

- [x] TypeScript types generated from the OpenAPI files
- [x] Every existing page connected; menus without a backend hidden by a setting
- [x] Editor and presentation page split into one component per module type, without untyped data
- [x] New parts: generate with AI, generation list, editor actions, estimated level, notifications

*Done when* AC-1 to AC-7 pass in the browser, and a Playwright test covers the main path.

### Step 14: Files ✅

IT: W8 · Lab: 17

- [x] Upload with size and type checks, folders, pinning, moving
- [x] Private downloads, including parts of audio and video files
- [x] File ids in lessons, homework and messages; a warning before deleting a used file
- [x] Free or self-made sample files

*Done when* the tests pass, including a file that is too large (413) and one of the wrong type (415).

### Step 15: Search and similar lessons ✅

IT: A1, A2, A8

- [x] Search index and ranking, search on the lesson and library pages
- [x] Similar lessons as context for generation, packed into a fixed size
- [x] Near-duplicate check in the quality gate

*Done when* the tests for A1, A2 and A8 pass, and a labelled set of queries exists.

### Step 16: Versions, workflow and curriculum order ✅

IT: A4, A5

- [x] Version history with comparison, and the share of an AI draft that was kept
- [x] Archive and restore
- [x] Prerequisites, refusal of cycles, suggestion of the next topic
- [x] *(optional)* Topic suggestions for generation
- [ ] *(optional)* Practice homework from a lesson

*Done when* the tests for A4 and A5 pass, and the flow works in the browser.

### Step 17: Messages ✅

Lab: 5

- [x] Conversations with files and voice messages, read marks, unread counts, clearing
- [x] Live delivery instead of polling

*Done when* two browsers exchange messages at once, and nobody can follow another conversation.

### Step 18: End-to-end review

IT: W9

- [ ] Record the path from generation to grading
- [ ] Accessibility checks on the main pages, and fixes for serious findings
- [ ] Review of all error messages, loading states and empty states
- [ ] Two or three usability sessions

*Done when* `docs/testing.md` lists the findings and fixes.

### Step 19: Containers and integrated review ✅

Lab: 6 · IT: W10, bonus

- [x] A small image for each service and the frontend, run without root rights
- [x] All parts in Compose; only the gateway publishes a port
- [x] Architecture documents compared with the built system, and a status for each requirement

*Done when* one command starts everything from a clean clone.

### Step 20: Central configuration

Lab: 7

- [ ] Config server, and settings that change while the services run: AI model, budgets, level thresholds, limits

*Done when* a changed value takes effect without a restart.

### Step 21: Resilience

Lab: 9, 12

- [ ] Timeouts, retries, circuit breakers and limits on parallel calls for all direct calls
- [ ] Demonstrations: a stopped copy, a slow service, an unavailable AI provider

*Done when* each row of the [failure table](architecture/service-communication.md#when-something-is-down) has been shown.

## Phase E: Testing and measurement (M5)

### Step 22: Test consolidation

Lab: 13 · IT: W11

- [ ] `docs/testing.md` with test plan, test data and results
- [ ] Contract, property, security and browser tests in CI, with published reports
- [ ] A repeatable set of 1,000 generated lessons for measurements

*Done when* the test plan links to the reports of a CI run.

### Step 23: Observability

Lab: 10, 14

- [ ] Traces across HTTP and Kafka
- [ ] Metrics and dashboards: response times, errors, cache, circuit breakers, waiting events, generation time and cost
- [ ] Structured logs with trace ids

*Done when* one trace shows the path from the gateway to the notification.

### Step 24: Scaling, API versions and security

Lab: 12, 15, 16, 17

- [ ] Two copies of content-service and ai-service, with requests visibly spread
- [ ] One address in two versions, with a notice on the old one
- [ ] OWASP Top 10 checklist, security headers, image scan, dependency updates

*Done when* stopping one copy does not interrupt users, and the checklist is complete.

### Step 25: Measurement and validation

IT: W12, W13, algorithms

- [ ] Benchmarks of each algorithm against its simpler alternative
- [ ] Search quality (P@5, nDCG@10) and accuracy of the level estimate
- [ ] Before and after: lesson list with cache, throughput with one and two copies
- [ ] About 20 real generations: success, attempts, level and cost, and a rating by a person
- [ ] Recovery: a service stopped in the middle of a job, a Kafka restart, an AI outage

*Done when* `docs/testing.md` contains method, results and limits, and `v1.0.0-rc1` is tagged.

## Phase F: Delivery (M6)

### Step 26: Delivery pipeline

Lab: 16 · IT: bonus

- [ ] Each change on `main` is tested, built into images and pushed to the registry

### Step 27: Reports and release

Lab: all deliverables · IT: W14, W15

- [ ] `docs/report/microservices-lab.md`: architecture, flows, design choices, communication and failures, scaling, evidence for each concept
- [ ] `docs/report/it-project.md`: problem, requirements, architecture, algorithms and measurements, technologies, tests, limitations, use of AI
- [ ] Presentation, demonstration checklist and backup video for each course
- [ ] Release `v1.0.0` with reports and API collection

*Done when* both submissions are handed in.

## Course coverage

### Weekly evidence of the IT Project

| Week | Evidence in this repository | Step | Status |
|---|---|---|---|
| W1 | [Concept](product/concept.md) | 3 | ✅ |
| W2 | [Requirements and acceptance criteria](product/functional-requirements.md) | 3 | ✅ |
| W3 | [Algorithms](architecture/algorithms.md) | 4 | ✅ |
| W4 | [Architecture](architecture/overview.md), [decision records](adr/README.md) | 5 | ✅ |
| W5 | Skeleton, [README](../README.md), CI | 6 | ✅ |
| W6 | Sign-in, lesson, AI draft with level check (fake provider) | 7–13 | ✅ |
| W7 | `docs/testing.md`: demonstration, limits, revised backlog | 11 | ⬜ |
| W8 | Seed data, invalid inputs, service failures | 10, 14 | ✅ |
| W9 | End-to-end scenario and findings | 18 | ⬜ |
| W10 | Integrated build, updated architecture, requirement status | 19 | ✅ |
| W11 | Test plan, test data, CI reports | 22 | ⬜ |
| W12 | Measurements before and after, recovery tests | 25 | ⬜ |
| W13 | Validation report, release candidate | 25 | ⬜ |
| W14 | Draft report, slides, demonstration checklist | 27 | ⬜ |
| W15 | Release, report, presentation | 27 | ⬜ |

### Grading criteria of the IT Project

The weights are in [course requirements](courses/course-requirements.md#it-project).

| Criterion | Shown by |
|---|---|
| Algorithmic complexity | A1–A9, Steps 4, 11, 12, 15, 16 and 25 |
| System design and architecture | Step 5, reviewed in Step 19 |
| Functional completeness | Steps 7–17 |
| Code quality and documentation | Steps 6 and 13, checks in CI |
| Appropriate technologies | Decision records |
| Innovation and creativity | Level check, own material as context, duplicate detection, share of the AI draft kept |
| Testing and validation | Tests in every step, Steps 22 and 25 |
| Presentation and reporting | Step 27 |
| Bonus | Steps 19 and 26 |

### Minimum for each submission

| Course | Required | Beyond the minimum |
|---|---|---|
| Microservices lab | Steps 6–10, 12 and 19, API collection, report, presentation | Steps 11, 20–24 and 26 |
| IT Project | Steps 3–13, 15 and 16, the core of 22 and 25, Step 27 | Steps 14, 17, 20, 21, 23, 24 and 26 |

### Differences from the lab sheet

The sheet allows other technologies (page 4).

| Lab sheet | PolSpeak | Reason |
|---|---|---|
| Java 17, Maven | Java 25, Gradle | [ADR 0003](adr/0003-java-spring-boot-gradle.md) |
| RabbitMQ or REST | Kafka and REST | [ADR 0008](adr/0008-kafka-with-transactional-outbox.md) |
| Hystrix | Resilience4j | Hystrix is no longer maintained |
| `RestTemplate` | HTTP clients generated from OpenAPI | [ADR 0004](adr/0004-api-first-with-openapi.md) |
| `spring.cloud.gateway.routes` | `spring.cloud.gateway.server.webflux.routes` | Renamed in newer versions |
| `bootstrap.properties` | `spring.config.import` | Replaced in newer versions |
| Tables created by `initialization-mode` | Flyway scripts | Changes are versioned |
| Postman | Bruno | Requests are text files that can be reviewed and run as scripts |

## Rules for every step

1. This project lives only in `kaanx03/polspeak-ai-cms`. The original production site and its repository are never touched, and none of its data, credentials or vendors are used.
2. Everything is in English: code, documents, seed data, interface and AI output.
3. The application can be demonstrated after every step.
4. A step ships its tests, its API requests and its part of the documentation.
5. A feature is finished or absent. Unused code is removed.
6. Student data never reaches the AI provider, and secrets never reach the repository.
