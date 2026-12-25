# 0005 Contract tests between services

**Status:** Accepted

## Situation

An OpenAPI file describes what an API looks like, but not what a particular caller relies on. Tests with hand-written mocks keep passing after the real service has changed.

## Decision

Every direct call and every event between services has a contract: an example that is stored with the provider. A generated test checks the provider against it, and the same example becomes a stub for the caller's tests. Stubs are published to the local Maven repository.

The tool is **Stubborn Contract**, the successor of Spring Cloud Contract, which [left the Spring project in July 2026](https://spring.io/blog/2026/07/06/spring-cloud-contract-transition-to-stubbornsh/).

## Alternatives

- **Pact.** Widely used and independent of the language, but sharing contracts works best with an extra broker, and all services here use Spring.
- **Only end-to-end tests.** They need the whole system, are slow, and find a broken contract late.

## Consequences

- A breaking change fails in the service that causes it.
- Services can be tested without starting the others.
- Contracts exist in two forms, OpenAPI and examples. They stay consistent because the provider has to satisfy both.
- The tool is young (version 0.2), and needs a fixed Jetty version in tests to work with Spring Boot 4.2.
