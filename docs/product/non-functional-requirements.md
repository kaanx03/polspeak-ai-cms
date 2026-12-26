# Non-functional requirements

How well the system has to work, and what the system itself has to provide. Priorities, sources, steps and status are explained in [functional requirements](functional-requirements.md).

## Quality requirements

Targets are measured on one laptop running the full system with seed data.

| ID | Area | Requirement | Priority | Source | Status |
|---|---|---|---|---|---|
| NFR-01 | Performance | 95% of lesson-list and lesson reads finish within 300 ms with 20 concurrent users. | Should | W2, W12 | Open |
| NFR-02 | Performance | 95% of searches over 1,000 lessons finish within 200 ms. | Should | W12 | Open |
| NFR-03 | Performance | A generation request is accepted within 1 s, and 90% of drafts are ready within 2 minutes. | Should | Own target | Open |
| NFR-04 | Reliability | No event is lost, and none takes effect twice, when the broker or a service restarts. | Must | Lab E, W12 | Done |
| NFR-05 | Reliability | When the AI provider is down, everything except generation keeps working. | Must | Lab E, W8 | Done |
| NFR-06 | Reliability | If a service is unavailable, the user sees a readable message within 5 s, never a blank page or a stack trace. | Must | Lab E, W9 | Partly |
| NFR-07 | Security | Passwords are stored only as salted hashes, and session tokens cannot be read by page scripts. | Must | Lab 17, IT | Done |
| NFR-08 | Security | No secret is committed to the repository; a scan in CI checks this. | Must | Lab 17, IT | Done |
| NFR-09 | Privacy | No student name, contact detail, message or submission is sent to the AI provider. | Must | W2, IT | Done |
| NFR-10 | Privacy | Only invented people appear in seed data, demos, screenshots and tests. | Must | W2, IT | Done |
| NFR-11 | Privacy | Deleting a student also deletes the account, homework, messages and uploaded files. | Must | W2, UI | Done |
| NFR-12 | Cost | AI spending has a configurable cap, with tokens and cost recorded per request. | Must | IT | Done |
| NFR-13 | AI quality | Of 20 real generations, at least 16 pass all checks within three attempts. | Should | IT | Open |
| NFR-14 | Accessibility | Automated checks find no serious or critical issue on sign-in, lesson list, editor, presenter and student portal. | Should | W9 | Open |
| NFR-15 | Testability | Every service has automated unit and integration tests that run in CI without an AI key. | Must | W5, W11, Lab 13 | Done |
| NFR-16 | Portability | The system starts from a clean clone with one documented command. | Must | Lab 6, W5 | Done |
| NFR-17 | Maintainability | Each service builds and tests on its own, and uses other services only through their published contracts. | Must | Lab E | Done |
| NFR-18 | Consistency | An assignment, a withdrawal or a deletion reaches every other service within 5 s while all of them are running. | Should | Own target | Partly |
| NFR-19 | Portability | No setting depends on one particular computer. Every value can be changed from outside, and only secrets have no default. | Must | Lab 6 | Done |

**Personal data.** A student record requires only a name. E-mail, phone, notes and parent contact details are optional.

## Requirements on the system itself

These describe the system rather than what its users do.

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| CR-01 | At least one service stores its data in PostgreSQL, MySQL or MongoDB, and the data survives a restart. | Must | Lab 2 | 8 | Done |
| CR-02 | Frequent reads are cached, and an update never leaves stale data in the cache. | Should | Lab 2 (optional part, page 25) | 8 | Done |
| CR-03 | Services register with a discovery server and find each other by name. | Must | Lab 3 | 9 | Done |
| CR-04 | All client traffic enters through one API gateway. | Must | Lab 4 | 9 | Done |
| CR-05 | The notification service is connected to the user service and to the classroom service (the "orders" counterpart), using Kafka. | Must | Lab 5 | 10, 12 | Done |
| CR-06 | Every service runs in a container, and the containers work together. | Must | Lab 6 | 19 | Done |
| CR-07 | Configuration is central and can change without redeployment. | Should | Lab 7 | 20 | Open |
| CR-08 | A failing service or AI provider is isolated by timeouts, retries and a circuit breaker. | Should | Lab 9, Lab E | 11, 21 | Partly |
| CR-09 | Requests can be traced across services; metrics and logs are collected. | Could | Lab 10, 14 | 23 | Open |
| CR-10 | The core algorithms are written by the team, with a complexity analysis, tests and measurements against a simpler alternative. | Must | W3, W12, IT | 4, 25 | Partly |
| CR-11 | At least one service runs in two or more copies, requests are spread across them, and stopping one copy does not stop the system. | Should | Lab 12, 16, Lab E | 21, 24 | Open |
| CR-12 | The AI provider sits behind one common interface and is chosen by configuration, so it can be replaced without changing the rest of the system. | Must | Own target | 11 | Partly |
| CR-13 | Requests are rate limited. A client over the limit gets "429 Too Many Requests" and is told when to retry. | Should | Lab 17 | 9, 21 | Done |
| CR-14 | One endpoint is offered in two API versions. | Could | Lab 15 | 24 | Open |

## What is missing

| ID | Missing |
|---|---|
| NFR-01, NFR-02, NFR-03, NFR-13 | Not measured yet, Step 25 |
| NFR-06 | A stopped service is answered at once, but one that hangs only after 30 s, Step 21 |
| NFR-14 | Automated accessibility checks, Step 18 |
| NFR-18 | Works in the browser tests, but the time is not measured, Step 25 |
| CR-07 | Configuration server, Step 20 |
| CR-08 | Timeouts and circuit breakers exist for calls between services and to the AI provider; tests with failing services are missing, Step 21 |
| CR-09 | Requests have an id in the logs; tracing and metrics are missing, Step 23 |
| CR-10 | The algorithms are written and tested; the measurements are missing, Step 25 |
| CR-11 | Copies are prepared but not tested, Steps 21 and 24 |
| CR-12 | Two adapters exist, but the one for real models is tested with simulated answers only, Step 11 |
| CR-14 | Second API version, Step 24 |

The design that meets these requirements is in [architecture](../architecture/overview.md).
