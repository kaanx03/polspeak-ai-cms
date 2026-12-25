# common-events

Sending and receiving events through Kafka. The format is described in [service communication](../../docs/architecture/service-communication.md#envelope).

| Part | Does |
|---|---|
| `EventEnvelope` | The common frame around every event |
| `EventPublisher` | Saves an event in the outbox, in the transaction of the change. It is sent to Kafka afterwards, in order, and again after an outage. |
| `EventHandler` | Handles an event once, in one copy of the service |
| `BroadcastEventHandler` | Receives events in every copy, for state that is kept in memory |

An event that keeps failing goes to the dead-letter topic, and an event that cannot be read goes there at once.

## Use it

```yaml
spring:
  flyway.locations: classpath:db/migration,classpath:db/events   # adds the two tables
polspeak.events:
  topic: polspeak.lesson-events                 # the topic of this service
  listen-to: polspeak.classroom-events          # topics whose events are handled
```

`polspeak.events.enabled: false` only writes events to the log, for running without Kafka.

## Tests

```bash
./gradlew -p libs/common-events test
./gradlew -p libs/common-events integrationTest   # Kafka and PostgreSQL through Testcontainers
```
