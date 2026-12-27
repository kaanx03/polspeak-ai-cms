# 0001 Five business services

**Status:** Accepted

## Situation

The backend has to be split into services that can be developed, run and explained separately. Too few services would hide the communication between them. Too many would mean more containers, contracts and failure cases than the features justify.

## Decision

There are five business services, cut along areas of meaning: **user**, **content**, **classroom**, **notification** and **ai**. A gateway and a discovery server support them.

Search and files belong to content-service. They work on lessons, change together with them and have no users of their own.

## Alternatives

- **Separate search and media services.** Two more deployments and several more calls for each lesson, without a separate team or a different load to justify them.
- **One application.** Simpler to run, but its areas could not be developed, run or scaled on their own.

## Consequences

- Each area has one place for its rules and data.
- content-service is the largest service. Search and files are separate packages inside it, so they can be moved out if they grow.
- An action that touches several areas needs a call or an event.
