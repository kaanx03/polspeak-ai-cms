# 0002 One repository with independent services

**Status:** Accepted

## Situation

A small team works on all services and the frontend. Services in one repository tend to grow together, because it is easy to use each other's classes.

## Decision

Everything lives in one repository, but every service is its own Gradle build and has to work if its folder is moved to a separate repository. The root build only joins them (a composite build).

Services share published contracts and two small technical libraries. They do not share business classes, database tables or generated clients.

## Alternatives

- **One repository per service.** A stronger separation, but a change across services needs several pull requests and versions.
- **One build with modules.** Less configuration, but a service could use another one's code with a single line.

## Consequences

- One clone and one pull request cover a whole feature.
- A forbidden dependency does not compile.
- Some code, such as small data classes, exists more than once. This is intended.
- All services read library versions from one file. A service that moves out takes a copy.
