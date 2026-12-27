# Service communication

Which services talk to each other, how, and what happens when one of them does not answer. The reasons are in [ADR 0007](../adr/0007-direct-calls-only-when-the-answer-is-needed.md) and [ADR 0008](../adr/0008-kafka-with-transactional-outbox.md).

## Ways to communicate

| Way | Used when | Example |
|---|---|---|
| Direct call (REST) | The caller cannot continue without the answer | Is this lesson published? |
| Event (Kafka) | Something has happened, and others react in their own time | Homework was graded |
| Work queue (Kafka) | A slow job must not get lost | Generate a lesson |
| Live push (WebSocket) | An open browser should see something new | Notification |
| Shared state (Redis) | The gateway needs a small fact on every request | This user signed out on all devices |

```mermaid
flowchart TD
  Q1{Does the caller need<br/>the answer to continue?}
  Q1 -->|No| E[Event]
  Q1 -->|Yes| Q2{Does it take more<br/>than a few seconds?}
  Q2 -->|No| D[Direct call]
  Q2 -->|Yes| W[Accept it, then use the work queue]
```

## Direct calls

There are three between services.

| Caller → called | Purpose | Why it is direct | If it fails |
|---|---|---|---|
| classroom → user | Create the login of a student | The teacher waits, and has to learn at once that an e-mail is already used | The profile stays without a login, and the teacher can try again |
| classroom → content | Before assigning: does the lesson exist, is it published, does it belong to this teacher? | The answer decides whether the action is allowed | The assignment is refused with a clear message |
| ai → content | Load the topic and similar lessons, check for near-duplicates | The prompt cannot be written without the topic | The job is deferred. If only the similar lessons are missing, it continues without them. |

**Rules**

- A called service does not call another one, so there are no chains and no circles.
- Every call goes through `ServiceCalls` in `common-web`. It finds the called service by its name in Eureka and adds the token of the calling service, a timeout and a circuit breaker.
- After repeated failures the called service is left alone for ten seconds, and callers get their answer at once. A refused request, such as 404 or 409, does not count as a failure.
- A call is retried only if repeating it is safe. A read without an answer is sent once more. Creating a login is not retried automatically; it carries the student's id, so the teacher can repeat it without creating a second one.
- Time limits: 1 second to connect and 1.8 seconds for an answer, so that both attempts fit into the gateway's 4.5 seconds. Writing an exercise or rewriting one waits for the AI provider, and uploading a file waits until it is stored; the gateway gives these 30 seconds.
- Every call is covered by a contract test.
- Internal addresses start with `/internal/` and are not reachable through the gateway.

## Events

An event names something that has happened. The sender does not know who listens.

| Event | Sender | Listeners and what they do |
|---|---|---|
| `user.registered` | user | notification: welcome message, printed to the console and stored |
| `lesson.draft-created` | content | notification: tell the teacher the draft is ready · ai: store the lesson id on the job · content, every copy: update the search index |
| `lesson.created`, `lesson.published`, `lesson.updated` | content | content, every copy: update the search index |
| `lesson.archived`, `lesson.deleted` | content | content, every copy: remove it from the index · classroom: mark assignments as unavailable |
| `learner.created`, `learner.updated`, `learner.account-linked` | classroom | content, notification: keep a small copy of who belongs to which teacher and login |
| `learner.deleted` | classroom | user: delete the login · content: remove access and files · notification: delete messages and notifications |
| `lesson.assigned`, `lesson.unassigned` | classroom | content: give or remove access · notification: tell the student |
| `homework.assigned`, `homework.submitted`, `homework.graded`, `homework.due-soon` | classroom | notification: tell the student or the teacher |
| `homework.deleted` | classroom | content: delete the attached files, except those kept in the library |
| `schedule.lesson-created`, `schedule.lesson-cancelled` | classroom | notification: tell the student |
| `generation.requested` | ai | ai: one worker takes the job |
| `generation.completed` | ai | content: save the draft |
| `generation.failed` | ai | notification: tell the teacher why |
| `conversation.cleared` | notification | content: delete the attached files |

### Topics

Each sending service has one topic, so the order of its events is kept.

| Topic | Key |
|---|---|
| `polspeak.user-events` | user id |
| `polspeak.lesson-events` | lesson id |
| `polspeak.classroom-events` | student id, or group id for group events |
| `polspeak.generation-events` | job id |
| `polspeak.conversation-events` | conversation id |

Each listening service is one consumer group. The exceptions are the search index and the live delivery, where every copy needs every event and therefore has its own group. An event about a lesson only says which one changed. Each copy reads the lesson from the database, and compares its whole index with the database every few minutes in case an event was missed.

### Envelope

```json
{
  "event_id": "7f0c2c1e-6f0b-4a53-9a55-0d6c5f0e9b11",
  "type": "homework.graded",
  "version": 1,
  "occurred_at": "2027-01-15T18:20:00Z",
  "producer": "classroom-service",
  "owner_id": "…",
  "payload": { }
}
```

A new optional field keeps the version. A change that would break a listener gets a new version, and both are sent until every listener has moved.

### Delivery

| Risk | Answer |
|---|---|
| A change is saved, but its event is never sent | **Outbox:** both are saved in one database transaction, and a background task sends the event |
| An event arrives twice | Each listener stores the ids it has handled and ignores repeats |
| Events about one student arrive in the wrong order | They share a key and therefore a partition |
| An event cannot be handled | After several tries with growing pauses it moves to a dead-letter topic, `<topic>.DLT` |

Events never contain a token. A background worker that has to call another service signs in as a service.

## Other connections

- **WebSocket.** notification-service pushes notifications and messages to the browser. Messages are sent over REST. Everything pushed is also stored, so a lost connection loses nothing.
- **Redis between user-service and the gateway.** user-service writes which sessions have ended, and the gateway checks it on each request. Only user-service may write it.
- **Public key.** Services load the key for checking tokens from user-service once and keep it. People who are signed in can go on working while user-service is down.
- **Files.** The browser uploads files to content-service. Other services store only its address, which ends with the file id. Events about deleted homework and conversations name these ids.

## Examples

### Generate a lesson

```mermaid
sequenceDiagram
  actor T as Teacher
  participant A as ai-service
  participant C as content-service
  participant P as AI provider
  participant N as notification-service
  T->>A: request a draft
  A-->>T: 202 accepted, job id
  A-)A: generation.requested
  A->>C: load topic and similar lessons
  A->>P: write the lesson
  A->>A: check structure, level, similarity
  A-)C: generation.completed
  C->>C: save as draft
  C-)N: lesson.draft-created
  N-)T: "Your draft is ready"
```

### Assign a lesson

```mermaid
sequenceDiagram
  actor T as Teacher
  participant R as classroom-service
  participant C as content-service
  participant N as notification-service
  T->>R: assign lesson to student
  R->>C: published and owned by this teacher?
  C-->>R: yes
  R-->>T: assigned
  R-)C: lesson.assigned, give access
  R-)N: lesson.assigned, tell the student
```

### Delete a student

```mermaid
sequenceDiagram
  actor T as Teacher
  participant R as classroom-service
  participant U as user-service
  participant C as content-service
  participant N as notification-service
  T->>R: delete student
  R-->>T: deleted
  R-)U: learner.deleted, delete the login
  R-)C: learner.deleted, remove access and files
  R-)N: learner.deleted, delete messages
```

A service that is down at that moment catches up when it returns, so the deletion always completes.

## Short delays

After an event, services agree within a moment and not instantly. A student may open a notification before content-service has given access. The page then tries again after a second and does not show an error.

## When something is down

| Down | Still works | Does not work |
|---|---|---|
| user | Everything, for people who are signed in | Signing in, creating logins |
| content | Students, homework without files, schedule, messages | Lessons, files, assigning lessons. Generation jobs wait. |
| classroom | Lessons, generation, messages | Students, homework, schedule |
| notification | Everything else | Messages and notifications. Missed notifications arrive later. |
| ai | Everything else | New drafts. Waiting jobs continue later. |
| AI provider | Everything except generation | New drafts are deferred, then fail with a message |
| Kafka | All direct actions | Notifications, new drafts and access changes wait, and nothing is lost |
| Redis | Reading and editing, a little slower | Generation stops, because the budget cannot be checked |

In every case the gateway answers with a readable message, never with a technical error.
