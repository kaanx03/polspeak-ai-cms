# 0004 API first with OpenAPI

**Status:** Accepted

## Situation

The frontend already expects certain addresses and data, and services call each other. If each side writes its own classes by hand, they drift apart, and the error appears only at run time.

## Decision

Each service owns an `openapi.yaml`, written before the code. The build generates the controllers and their delegate interfaces from it, and the service implements the delegates, so no controller is written by hand. Each caller generates its own client. Generated code is not committed.

## Alternatives

- **Generate the description from the code.** Less to write, but the contract then follows the implementation and changes by accident.
- **Generate only the server interfaces** and write the controllers. A missing operation would fail the build, but each service would keep its own web classes.
- **A shared client library.** Every caller would have to update together with the provider.

## Consequences

- If the code and the contract disagree, the build fails.
- One exception: the delegate interfaces have default methods, so an operation that nothing implements answers 501 at run time. The contract, integration and API tests have to reach every operation.
- Frontend types can be generated from the same files.
- An API change starts with a change to a file that is easy to review.
- The build has an extra generation step.
