# 0009 One database schema per service

**Status:** Accepted

## Situation

Each service has to own its data. A separate database server for each one would multiply the containers.

## Decision

One PostgreSQL server holds one database with a schema for each service. Each service has its own database user that can reach only its own schema, and changes its tables through numbered Flyway scripts.

Lesson modules are stored as one JSON document, because the 19 types differ and are always loaded together.

## Alternatives

- **One database server per service.** Stronger isolation, but five servers to run for no functional gain.
- **Shared tables.** Easy queries, but no service could change its tables without breaking others.
- **MongoDB for lessons.** Fits the module structure, but adds a second kind of database. PostgreSQL stores JSON well enough.

## Consequences

- Queries across services are impossible, even by accident. Services use calls, events and small copies.
- A schema can move to its own server by changing an address.
- The database server is shared, so its failure affects all services.
