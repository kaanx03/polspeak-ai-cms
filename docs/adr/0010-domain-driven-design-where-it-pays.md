# 0010 Domain-driven design where it pays

**Status:** Accepted

## Situation

Some services contain many rules, such as publishing, homework states and quality checks. Others mostly store and return data. One style for all would be too little for the first group or too much for the second.

## Decision

- **content, classroom and ai** follow domain-driven design: areas first, then the layers `api`, `application`, `domain` and `infrastructure`.
- **user and notification** use simple layers: controller, service, repository, entity.

Each service is one bounded context with its own terms, listed in the [domain model](../architecture/domain-model.md). Domain classes are also the database entities.

## Alternatives

- **Simple layers everywhere.** Less structure to learn, but rules would spread over large service classes.
- **Strict domain-driven design with separate persistence classes.** A cleaner domain, but twice the classes and much mapping code.

## Consequences

- Rules can be tested without Spring or a database.
- A structure test keeps the dependencies pointing inwards.
- There are two styles to know. The table in [backend structure](../architecture/backend-structure.md#code-structure) says which applies.
- Domain classes contain database annotations.
