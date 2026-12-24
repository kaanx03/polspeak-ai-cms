# Requirements

## Microservices lab

Source: [laboratory-2026Z.pdf](laboratory-2026Z.pdf). The assignment is a simplified e-commerce platform, and "students are free to propose a different project" (page 2).

**Required concepts** (page 7)

| # | Concept | What the sheet asks | Pages |
|---|---|---|---|
| 1 | Basic microservice | A Spring Boot REST service with create, read, update and delete for a "User" | 14–24 |
| 2 | Data persistence and caching | A new "products" service on PostgreSQL, MySQL or MongoDB. Caching is marked **optional**: "perhaps using Redis (or Caffeine)" | 25–35 |
| 3 | Service discovery | Eureka or Consul, with the services registered in it | 36–44 |
| 4 | API gateway | Zuul or Spring Cloud Gateway as the main entry point, routing to the right service | 45–53 |
| 5 | Inter-service communication | A "Notification" service connected to the "User" and "Orders" services, through REST or RabbitMQ. In the sheet's example it prints each event to the console | 54–65 |
| 6 | Containers | The services run in Docker and can still communicate | 66–72 |

**Voluntary concepts** (page 7). Only 7 and 9 have instructions; the others are titles, so their content is our interpretation.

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

**Sample evaluation criteria** (page 6): functionality and completeness; code quality; inter-service communication and error handling; scalability and resilience considerations; quality of the report. The same page says that "the final code should be individual work".

## IT Project

Source: [roadmapForITProject.txt](roadmapForITProject.txt). Workshops are a sequence, not due dates.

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
