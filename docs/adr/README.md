# Architecture decision records

Each record describes one decision that shapes the system: the situation, what was chosen, what else was possible, and what follows from it.

| # | Decision |
|---|---|
| [0001](0001-five-business-services.md) | Five business services |
| [0002](0002-monorepo-with-independent-services.md) | One repository with independent services |
| [0003](0003-java-spring-boot-gradle.md) | Java 25, Spring Boot 4.2 and Gradle |
| [0004](0004-api-first-with-openapi.md) | API first with OpenAPI |
| [0005](0005-contract-tests-between-services.md) | Contract tests between services |
| [0006](0006-gateway-and-service-discovery.md) | Spring Cloud Gateway and Eureka |
| [0007](0007-direct-calls-only-when-the-answer-is-needed.md) | Direct calls only when the answer is needed |
| [0008](0008-kafka-with-transactional-outbox.md) | Kafka with a transactional outbox |
| [0009](0009-one-database-schema-per-service.md) | One database schema per service |
| [0010](0010-domain-driven-design-where-it-pays.md) | Domain-driven design where it pays |
| [0011](0011-redis-for-shared-state.md) | Redis for shared state |
| [0012](0012-jwt-in-a-secure-cookie.md) | JWT in a secure cookie |
| [0013](0013-replaceable-ai-provider.md) | Replaceable AI provider |
| [0014](0014-own-search-index.md) | Own search index in content-service |

## Adding or changing a record

- Copy the structure of an existing record, and use the next number.
- A record is needed when a choice affects several services or is expensive to reverse. Smaller choices belong in the code or the service's README.
- An accepted decision is not rewritten. A new record replaces it, and the old one gets the status *Replaced by 00nn*.
