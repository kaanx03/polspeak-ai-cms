# Requirements

What PolSpeak is, what both courses ask for, and what the system must do to meet that. The order of work is in the [roadmap](roadmap.md), and the design is in [architecture](architecture.md) and [algorithms](algorithms.md).

## 1. Concept

**Problem.** English teachers who prepare their own lessons spend much of their time writing exercises and matching them to a learner's level. The material ends up spread over documents, exercise sites and chat. General AI chatbots write exercises quickly, but the result has no fixed structure, may miss the requested level, and still has to be copied into something a student can use.

**Solution.** PolSpeak is a content management system for English lessons at CEFR levels A1–C2. A teacher requests a draft on a topic and level, the system generates and checks it, and the teacher edits, publishes and assigns it. AI only produces drafts; a teacher publishes every lesson.

**Objectives**

1. Take a lesson from topic to graded homework in one system.
2. Generate only drafts that pass automatic checks for structure, level and duplication.
3. Implement and measure the core algorithms in the project instead of calling a library for them.
4. Stay usable when a part fails, including the AI provider.

**Users**

| User | Needs |
|---|---|
| Teacher | Prepare lessons faster, reuse material, manage students, homework and schedule |
| Student | See assigned lessons and homework, practise, hand in work, get a grade |
| Administrator | Manage accounts |

**Features**

- **Lesson CMS:** editor with 19 module types, versions, publishing workflow, curriculum, media library and search.
- **AI generation:** draft lessons and exercises, level check, duplicate detection and a usage budget.
- **Classroom:** students, groups, schedule, lesson assignment, homework and grading.
- **Communication:** notifications and teacher–student messages.

**Risks**

| Risk | Response |
|---|---|
| Scope is too large | *Must* requirements are built first; the others can be dropped |
| AI output is wrong or at the wrong level | Automatic checks, then teacher review |
| AI cost or outage | Usage budget, and a mock generator for tests and demos |
| Personal data of students, who may be minors | Invented data only; no student data is sent to the AI provider |

**Open questions**

- Which levelled-text data sets have a suitable licence for level estimation? (Step 4)
- How closely does the automatic level estimate match a teacher's judgement? (Step 25)

**Out of scope:** payments, video calls, native mobile apps, interface or target languages other than English, and publishing AI output without a teacher's review.

## 2. Course requirements

### 2.1 Microservices lab

Source: [courses/microservices-lab.pdf](courses/microservices-lab.pdf). The assignment is a simplified e-commerce platform, and "students are free to propose a different project" (page 2).

**Required concepts** (page 7)

| # | Concept | What the sheet asks | Pages |
|---|---|---|---|
| 1 | Basic microservice | A Spring Boot REST service with create, read, update and delete for a "User" | 14–24 |
| 2 | Data persistence and caching | A new "products" service on PostgreSQL, MySQL or MongoDB. Caching is marked **optional**: "perhaps using Redis (or Caffeine)" | 25–35 |
| 3 | Service discovery | Eureka or Consul, with the services registered in it | 36–44 |
| 4 | API gateway | Zuul or Spring Cloud Gateway as the main entry point, routing to the right service | 45–53 |
| 5 | Inter-service communication | A "Notification" service connected to the "User" and "Orders" services, through REST or RabbitMQ. In the sheet's example it prints each event to the console | 54–65 |
| 6 | Containers | The services run in Docker and can still communicate | 66–72 |

**Voluntary concepts** (page 7). Only 7 and 9 have instructions; the others are listed by title.

| # | Concept | Group |
|---|---|---|
| 7 | Centralized configuration: change settings without redeploying (pages 73–79) | Volunteers 1 |
| 8 | Authentication and authorization | Volunteers 1 |
| 9 | Resilience: circuit breaker, retries, timeouts, bulkheads, failover (pages 80–88) | Volunteers 1 |
| 10 | Distributed tracing | Volunteers 1 |
| 11 | Event-driven architecture | Volunteers 1 |
| 12 | Load balancing | Volunteers 2 |
| 13 | Microservices testing | Volunteers 2 |
| 14 | Monitoring and logging | Volunteers 2 |
| 15 | API versioning | Volunteers 2 |
| 16 | Deployment and scaling | Volunteers 2 |
| 17 | Security best practices | Volunteers 2 |

**Proposed modules** (page 3). These are a proposal, and PolSpeak maps them to its own topic.

| Lab module | Asks for | In PolSpeak |
|---|---|---|
| Product | CRUD, search by attributes | Lessons and curriculum |
| Order and cart | Add and remove items, place and track an order | Assigning lessons and homework, submitting, grading |
| User and authentication | Registration, login, JWT | Teacher, student and administrator accounts |
| Review and rating | Rate products, show the average | Rating a lesson (optional) |

**Suggested technologies** (page 4): Spring Boot, Eureka, H2, Spring Cloud Gateway or Zuul, Docker and Kubernetes. "It is possible to use another technological stack."

**Deliverables** (page 5): a detailed report on architecture, flow and design choices; the source code of each service with its configuration; Postman collections or scripts for each service; a presentation that demonstrates the platform.

**Sample evaluation criteria** (page 6): functionality and completeness; code quality; inter-service communication and error handling; scalability and resilience considerations; quality of the report. Collaboration is encouraged, but the final code should be individual work.

### 2.2 IT Project

Sources: [courses/it-project-weekly-plan.txt](courses/it-project-weekly-plan.txt) for the workshops, and the course guide for the topic and grading. Workshops are a sequence, not due dates.

| Week | Milestone | Expected evidence |
|---|---|---|
| W1 | M1 Proposal and scope | One-page concept: objectives, users, features, risks, open questions |
| W2 | M1 | Requirements list and acceptance criteria for the first usable version |
| W3 | M2 Algorithm and architecture design | Algorithm decision note with complexity analysis and a small test example |
| W4 | M2 | Architecture diagram, interface sketch and technology rationale |
| W5 | M3 Working prototype | Runnable skeleton with README and first automated checks |
| W6 | M3 | Demonstrable feature slice, connected to the computational core, with focused tests |
| W7 | M3 | Prototype demonstration, limitations and revised backlog |
| W8 | M4 Integrated system | Integration path with reproducible test data; invalid inputs and service failures handled |
| W9 | M4 | End-to-end scenario and documented issues: usability, accessibility, error messages |
| W10 | M4 | Integrated build, updated architecture and requirement status |
| W11 | M5 Testing and validation | Test plan, test data and automated test results |
| W12 | M5 | Baseline and revised measurements with method and limitations; failure recovery tested |
| W13 | M5 | Validation report and release candidate |
| W14 | M6 Final delivery | Draft report, slides or outline, and demo checklist |
| W15 | M6 | Final repository or build, report, presentation and demonstration evidence |

In every workshop, decisions, code changes and evidence are recorded in the repository, and the session ends with a demonstration, a next action and any blocker.

**Topic:** *Custom CMS with AI-Driven Content Generation*. Every technology choice must be justified.

**Grading**

| Criterion | Weight |
|---|---|
| Algorithmic complexity | 20% |
| System design and architecture | 20% |
| Functional completeness | 15% |
| Code quality and documentation | 10% |
| Use of appropriate technologies | 10% |
| Innovation and creativity | 10% |
| Testing and validation | 10% |
| Presentation and reporting | 5% |
| Bonus: containerization, CI/CD or public cloud deployment | up to 10% |

## 3. How to read the tables

**Priority:** *Must* is needed to meet a course requirement or the main scenario. *Should* is expected in the final version. *Could* is done if time remains.

**Source:** *Lab n* is a concept number, *Lab products / users / orders / reviews* is a proposed module, *Lab D* is a deliverable and *Lab E* an evaluation criterion, all in section 2.1. *W n* is a workshop in section 2.2, and *IT* is that course's topic and grading. *UI* is behaviour the existing frontend expects. *Own target* is set by the project.

**Step** is the step in the [roadmap](roadmap.md).

## 4. Functional requirements

### Accounts and access

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| FR-01 | User accounts can be created, read, updated and deleted through an API by an administrator. | Must | Lab 1 | 7 |
| FR-02 | A teacher can register. The account becomes active through an invite code or administrator approval. | Must | Lab users, IT | 7 |
| FR-03 | A teacher or student can sign in and out; the session is based on a JWT. | Must | Lab users, UI | 7, 9 |
| FR-04 | Each request is allowed or refused by role (teacher, student, administrator) and by ownership. | Must | Lab users, Lab 8 | 7, 9 |
| FR-05 | A teacher can create a sign-in account for a student. | Must | UI | 16 |
| FR-06 | A user can change their display name and password, and sign out on all devices. | Should | UI | 7 |

### Lessons and curriculum

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| FR-10 | A teacher can create, read, update and delete lessons built from the editor's 19 module types. | Must | Lab products, Lab 2, IT, UI | 8, 10 |
| FR-11 | Lessons can be filtered by level, topic and status. | Must | Lab products | 8 |
| FR-12 | Invalid lesson content is rejected with a message that names the module at fault. | Must | W8 | 8 |
| FR-13 | A lesson moves through draft, published and archived. Students never see drafts or archived lessons. | Must | IT | 15 |
| FR-14 | A teacher can manage curriculum topics per level. | Must | IT, UI | 8 |
| FR-15 | Topics can have prerequisites. A cycle is rejected, and the system suggests the next topic. | Must | IT | 15 |
| FR-16 | Every saved version of a lesson is kept, and two versions can be compared. | Must | IT | 15 |
| FR-17 | Full-text search returns lessons ranked by relevance. | Must | IT | 14 |
| FR-18 | A teacher can reorder the lessons within a level. | Should | UI | 8 |
| FR-19 | A teacher or student can open a lesson in full-screen presentation mode and check answers on screen. | Must | UI | 10 |

### AI content generation

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| FR-20 | A teacher can request a draft lesson by topic, level, exercise mix and an optional note. | Must | IT | 11 |
| FR-21 | Generation runs in the background. The teacher sees its progress and is told when it finishes or fails. | Must | IT, Lab 5 | 11, 13 |
| FR-22 | Generated content is saved only as a draft, marked as AI-made, and never published automatically. | Must | IT | 11 |
| FR-23 | A draft is saved only if it passes the structure checks, for example that every quiz question has exactly one correct option. | Must | IT | 11 |
| FR-24 | The system estimates the CEFR level of generated text and rejects drafts that miss the requested level. | Must | IT | 11 |
| FR-25 | The system detects drafts that nearly duplicate an existing lesson. | Must | IT | 14 |
| FR-26 | Generation uses the teacher's most relevant existing material as context, within a fixed size limit. | Must | IT | 14 |
| FR-27 | Each teacher has a daily AI usage budget. When it is spent, the request is refused with a clear message. | Must | IT | 11 |
| FR-28 | In the editor, a teacher can add an exercise from a text, make one easier or harder, or simplify a text to a level. | Should | IT | 11 |
| FR-29 | The system shows how much of an AI draft remained in the published lesson. | Should | IT | 15 |

FR-24 to FR-27, together with FR-15 to FR-17, contain the algorithms that the IT Project assesses. Step 4 decides on the methods.

### Media

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| FR-30 | A teacher can upload files and use them in lessons and homework. | Must | UI, W8 | 12 |
| FR-31 | Files that are too large or of an unsupported type are rejected with a clear message. | Must | W8 | 12 |
| FR-32 | A teacher can organise files in folders, pin them, move them and preview them. | Should | UI | 12 |

### Classroom

This is the counterpart of the lab's order module: assigning corresponds to placing an order, and submission and grading correspond to tracking it.

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| FR-40 | A teacher can manage students and groups. | Must | UI, IT | 16 |
| FR-41 | A teacher can assign a published lesson to a student and withdraw it. The student sees only assigned lessons. | Must | Lab orders, UI | 16 |
| FR-42 | A teacher can assign homework with files, links and a due date. | Must | Lab orders, UI | 16 |
| FR-43 | A student can hand in homework with files and a note, and withdraw it until it is graded. | Must | Lab orders, UI | 16 |
| FR-44 | A teacher can grade homework, and the student sees the status and grade. | Must | Lab orders, UI | 16 |
| FR-45 | A teacher can schedule single and weekly lessons and keep a lesson history. | Should | UI, IT | 16 |
| FR-46 | The schedule warns about overlapping lessons. | Should | IT | 16 |
| FR-47 | A student can rate a finished lesson, and the average appears in the lesson list. | Could | Lab reviews | 16 |

### Notifications and messages

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| FR-50 | Registering a user produces a notification, stored and printed to the console. | Must | Lab 5 | 13 |
| FR-51 | Assigning, submitting and grading homework, and assigning a lesson, notify the person concerned. | Must | Lab 5 | 13, 16 |
| FR-52 | A user can list notifications and mark them as read. | Should | IT | 13 |
| FR-53 | Notifications appear without reloading the page. | Should | IT | 13 |
| FR-54 | A teacher and a student can exchange messages with attachments and unread counts. | Should | UI, IT | 17 |

## 5. Requirements on the system itself

These describe the system rather than what its users do.

| ID | Requirement | Priority | Source | Step |
|---|---|---|---|---|
| CR-01 | At least one service stores its data in PostgreSQL, MySQL or MongoDB, and the data survives a restart. | Must | Lab 2 | 8 |
| CR-02 | Frequent reads are cached, and an update never leaves stale data in the cache. | Should | Lab 2 (optional part, page 25) | 8 |
| CR-03 | Services register with a discovery server and find each other by name. | Must | Lab 3 | 9 |
| CR-04 | All client traffic enters through one API gateway. | Must | Lab 4 | 9 |
| CR-05 | The notification service is connected to the user service and to the classroom service (the "orders" counterpart), using Kafka. | Must | Lab 5 | 13, 16 |
| CR-06 | Every service runs in a container, and the containers work together. | Must | Lab 6 | 19 |
| CR-07 | Configuration is central and can change without redeployment. | Should | Lab 7 | 20 |
| CR-08 | A failing service or AI provider is isolated by timeouts, retries and a circuit breaker. | Should | Lab 9, Lab E | 11, 21 |
| CR-09 | Requests can be traced across services; metrics and logs are collected. | Could | Lab 10, 14 | 23 |
| CR-10 | The core algorithms are written by the team, with a complexity analysis, tests and measurements against a simpler alternative. | Must | W3, W12, IT | 4, 25 |
| CR-11 | At least one service runs in two or more copies, requests are spread across them, and stopping one copy does not stop the system. | Should | Lab 12, 16, Lab E | 21, 24 |
| CR-12 | The AI provider sits behind one common interface and is chosen by configuration, so it can be replaced without changing the rest of the system. | Must | Own target | 11 |
| CR-13 | Requests are rate limited. A client over the limit gets "429 Too Many Requests" and is told when to retry. | Should | Lab 17 | 21 |
| CR-14 | One endpoint is offered in two API versions. | Could | Lab 15 | 24 |

**Deliverables**

| ID | Deliverable | Priority | Source | Step |
|---|---|---|---|---|
| DR-01 | Lab report on architecture, flow and design choices | Must | Lab D | 27 |
| DR-02 | Source code and configuration for each service | Must | Lab D | 6–19 |
| DR-03 | Postman collection covering each service | Must | Lab D | 7–19 |
| DR-04 | Lab presentation with a working demonstration | Must | Lab D | 27 |
| DR-05 | Evidence for each of the 15 workshops, kept in the repository | Must | W1–W15 | 3–27 |
| DR-06 | IT Project report, presentation and demonstration evidence | Must | W14, W15 | 27 |

## 6. Non-functional requirements

Targets are measured on one laptop running the full system with seed data.

| ID | Area | Requirement | Priority | Source |
|---|---|---|---|---|
| NFR-01 | Performance | 95% of lesson-list and lesson reads finish within 300 ms with 20 concurrent users. | Should | W2, W12 |
| NFR-02 | Performance | 95% of searches over 1,000 lessons finish within 200 ms. | Should | W12 |
| NFR-03 | Performance | A generation request is accepted within 1 s, and 90% of drafts are ready within 2 minutes. | Should | Own target |
| NFR-04 | Reliability | No event is lost, and none takes effect twice, when the broker or a service restarts. | Must | Lab E, W12 |
| NFR-05 | Reliability | When the AI provider is down, everything except generation keeps working. | Must | Lab E, W8 |
| NFR-06 | Reliability | If a service is unavailable, the user sees a readable message within 5 s, never a blank page or a stack trace. | Must | Lab E, W9 |
| NFR-07 | Security | Passwords are stored only as salted hashes, and session tokens cannot be read by page scripts. | Must | Lab 17, IT |
| NFR-08 | Security | No secret is committed to the repository; a scan in CI checks this. | Must | Lab 17, IT |
| NFR-09 | Privacy | No student name, contact detail, message or submission is sent to the AI provider. | Must | W2, IT |
| NFR-10 | Privacy | Only invented people appear in seed data, demos, screenshots and tests. | Must | W2, IT |
| NFR-11 | Privacy | Deleting a student also deletes the account, homework, messages and uploaded files. | Must | W2, UI |
| NFR-12 | Cost | AI spending has a configurable cap, with tokens and cost recorded per request. | Must | IT |
| NFR-13 | AI quality | Of 20 real generations, at least 16 pass all checks within three attempts. | Should | IT |
| NFR-14 | Accessibility | Automated checks find no serious or critical issue on sign-in, lesson list, editor, presenter and student portal. | Should | W9 |
| NFR-15 | Testability | Every service has automated unit and integration tests that run in CI without an AI key. | Must | W5, W11, Lab 13 |
| NFR-16 | Portability | The system starts from a clean clone with one documented command. | Must | Lab 6, W5 |

**Personal data.** A student record requires only a name. E-mail, phone, notes and parent contact details are optional.

## 7. Acceptance criteria for the first usable version

The first usable version is one complete path: **sign in → AI draft → edit → publish → assign → the student opens and solves it.**

It uses FR-03, 04, 05, 10, 12, 19, 20–24, 27, 40 and 41, and the publishing part of FR-13. It runs with a mock AI generator, so the result is repeatable.

**AC-1 Sign in** (FR-03, FR-04)
- Given an active teacher account, when the teacher signs in with the right password, then the dashboard opens.
- Given a wrong password, when the teacher signs in, then access is refused and the message does not reveal whether the e-mail exists.
- Given a signed-in student, when they request a teacher-only function, then they get "403 Forbidden".

**AC-2 Generate a draft** (FR-20 to FR-23)
- Given a teacher and a curriculum topic, when they request a B1 lesson with a text, a quiz and a gap-fill, then the request is accepted at once and progress is shown.
- Given generation has succeeded, when the teacher opens the result, then it is a draft marked as AI-made that contains the three requested module types.

**AC-3 Reject bad output** (FR-23, FR-24)
- Given the generator returns a quiz question with two correct options, when the checks run, then that output is not saved as it stands: it is repaired or generated again.
- Given the output still fails after the last attempt, then no lesson is created and the teacher sees the reason.
- Given a B1 request and a text estimated at C1, when the level check runs, then the text is rejected.

**AC-4 Stay within budget and survive an outage** (FR-27, NFR-05)
- Given a teacher whose daily budget is spent, when they request a draft, then it is refused, the message says when the budget renews, and the AI provider is not called.
- Given the AI provider is down, when a teacher requests a draft, then they are told that generation is delayed or has failed, and they can still edit lessons by hand.

**AC-5 Edit and publish** (FR-10, FR-12, FR-13)
- Given an AI draft, when the teacher changes a question and saves, then the change is there after a reload.
- Given a gap-fill with a blank that has no answer, when the teacher saves, then the save is refused and the message names that module.
- Given a valid draft, when the teacher publishes it, then its status is published.

**AC-6 Assign** (FR-05, FR-40, FR-41)
- Given a published lesson and a student with an account, when the teacher assigns it, then it appears in that student's portal.
- Given a draft lesson, when the teacher tries to assign it, then the assignment is refused.
- Given a lesson that was not assigned to a student, when that student opens its address directly, then the content is not shown.

**AC-7 Solve** (FR-19)
- Given an assigned lesson, when the student answers a quiz question and checks it, then the screen shows whether the answer is correct.
- Answers are checked on screen and not stored. Graded work goes through homework, FR-42 to FR-44.

AC-1 to AC-5 are delivered by Step 11, and AC-6 and AC-7 by Step 16.

## 8. Coverage of both courses

| Course requirement | Covered by |
|---|---|
| Lab 1 Basic microservice | FR-01 |
| Lab 2 Persistence and caching | CR-01, CR-02, FR-10, FR-11 |
| Lab 3 Service discovery | CR-03 |
| Lab 4 API gateway | CR-04 |
| Lab 5 Inter-service communication | CR-05, FR-50, FR-51, NFR-04 |
| Lab 6 Containers | CR-06, NFR-16 |
| Lab module: products | FR-10, FR-11 |
| Lab module: users | FR-01 to FR-04 |
| Lab module: orders | FR-41 to FR-44 |
| Lab module: reviews | FR-47 |
| Lab deliverables | DR-01 to DR-04 |
| Lab 7 Centralized configuration | CR-07 |
| Lab 8 Authentication and authorization | FR-03, FR-04 |
| Lab 9 Resilience | CR-08, NFR-05, NFR-06 |
| Lab 10 and 14 Tracing, monitoring and logging | CR-09 |
| Lab 11 Event-driven architecture | CR-05, FR-21, NFR-04 |
| Lab 12 and 16 Load balancing, deployment and scaling | CR-11 |
| Lab 13 Testing | NFR-15 |
| Lab 15 API versioning | CR-14 |
| Lab 17 Security | CR-13, NFR-07, NFR-08 |
| IT Project topic: CMS | FR-10 to FR-19, FR-30 to FR-32 |
| IT Project topic: AI generation | FR-20 to FR-29 |
| W2 data, privacy, reliability, performance | NFR-01 to NFR-11 |
| W3 and W12 computational core and measurement | CR-10, NFR-01 to NFR-03 |
| W8 invalid inputs and service failures | FR-12, FR-31, NFR-05, NFR-06 |
| W9 usability, accessibility, error messages | NFR-06, NFR-14 |
| W11 and W13 testing and validation | NFR-13, NFR-15 |
| W14 and W15 report and presentation | DR-06 |
