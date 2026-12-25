# 0007 Direct calls only when the answer is needed

**Status:** Accepted

## Situation

Services have to work together. A direct call makes the caller depend on the other service at that moment, while an event makes the effect arrive later and is harder to follow.

## Decision

A service calls another one directly only if it cannot continue without the answer. This leaves three calls:

- classroom → user, to create a student's login
- classroom → content, to check a lesson before assigning it
- ai → content, to load context for a prompt

Everything else is an event. Generating a lesson takes too long for a request, so it is accepted at once and processed from a queue. Short AI actions in the editor stay direct, because the teacher is waiting for them.

## Alternatives

- **REST for everything.** Easy to follow, but deleting a student would need three calls, and any failure would leave the system half changed. A notification that cannot be sent would block grading.
- **Events for everything.** The least coupling, but a simple question such as "is this lesson published?" would need two events and a waiting state.
- **gRPC or GraphQL.** Useful for many or large internal calls, not for three small ones.

## Consequences

- One failing service rarely stops another.
- A new listener can be added without changing the sender.
- Services agree after a short delay, and screens have to allow for it.
- No call chain is longer than one step.

The full list of calls and events is in [service communication](../architecture/service-communication.md).
