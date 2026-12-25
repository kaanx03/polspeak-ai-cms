# Course requirements

PolSpeak is submitted to two courses. This page lists what each one asks for and which [functional](../product/functional-requirements.md) and [non-functional](../product/non-functional-requirements.md) requirements cover it.

## Microservices lab

Source: [microservices-lab.pdf](microservices-lab.pdf). The assignment is a simplified e-commerce platform, and "students are free to propose a different project" (page 2).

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

## IT Project

Sources: [it-project-weekly-plan.txt](it-project-weekly-plan.txt) for the workshops, and the course guide for the topic and grading. Workshops are a sequence, not due dates.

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

## Deliverables of this project

| ID | Deliverable | Priority | Source | Step |
|---|---|---|---|---|
| DR-01 | Lab report on architecture, flow and design choices | Must | Lab D | 27 |
| DR-02 | Source code and configuration for each service | Must | Lab D | 6–19 |
| DR-03 | API request collection and scripts covering each service (Bruno) | Must | Lab D | 7–19 |
| DR-04 | Lab presentation with a working demonstration | Must | Lab D | 27 |
| DR-05 | Evidence for each of the 15 workshops, kept in the repository | Must | W1–W15 | 3–27 |
| DR-06 | IT Project report, presentation and demonstration evidence | Must | W14, W15 | 27 |

## Coverage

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
| Lab 17 Security | CR-13, FR-07, NFR-07, NFR-08 |
| IT Project topic: CMS | FR-10 to FR-19, FR-30 to FR-33 |
| IT Project topic: AI generation | FR-20 to FR-29, FR-60 to FR-64 |
| W2 data, privacy, reliability, performance | NFR-01 to NFR-11, NFR-18 |
| W3 and W12 computational core and measurement | CR-10, NFR-01 to NFR-03 |
| W8 invalid inputs and service failures | FR-12, FR-31, NFR-05, NFR-06 |
| W9 usability, accessibility, error messages | NFR-06, NFR-14 |
| W11 and W13 testing and validation | NFR-13, NFR-15 |
| W14 and W15 report and presentation | DR-06 |
