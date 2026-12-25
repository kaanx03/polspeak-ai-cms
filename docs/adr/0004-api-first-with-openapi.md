# 0004 API first with OpenAPI

**Status:** Accepted

## Situation

The frontend already expects certain addresses and data, and services call each other. If each side writes its own classes by hand, they drift apart, and the error appears only at run time.

## Decision

Each service owns an `openapi.yaml`, written before the code. The build generates the server interface from it, and each caller generates its own client. Generated code is not committed.

## Alternatives

- **Generate the description from the code.** Less to write, but the contract then follows the implementation and changes by accident.
- **A shared client library.** Every caller would have to update together with the provider.

## Consequences

- If the code and the contract disagree, the build fails.
- Frontend types can be generated from the same files.
- An API change starts with a change to a file that is easy to review.
- The build has an extra generation step.
