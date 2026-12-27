# 0003 Java 25, Spring Boot 4.2 and Gradle

**Status:** Accepted

## Situation

A common starting point for Spring microservices is Java 17 with Maven. Several components often used with it are no longer maintained, such as Hystrix.

## Decision

- **Java 25**, the current long-term support release
- **Spring Boot 4.2** with **Spring Cloud 2026.0** and **Spring AI 2.1**
- **Gradle 9** with Kotlin build files, started through the wrapper

Services use blocking code on virtual threads.

## Alternatives

- **Maven.** Well known, but it has no equal to composite builds, which [ADR 0002](0002-monorepo-with-independent-services.md) relies on. Code generation and separate test types also take more configuration.
- **Reactive code everywhere.** Handles many connections, but is harder to read and debug. Virtual threads give most of the benefit.

## Consequences

- Some names and dependencies differ from older examples. Resilience4j takes the place of Hystrix.
- Only a JDK is needed to build. Gradle is downloaded by the wrapper.
- The gateway is the one reactive application, because its Redis rate limiter requires it.
