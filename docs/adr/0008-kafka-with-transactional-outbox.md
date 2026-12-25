# 0008 Kafka with a transactional outbox

**Status:** Accepted

## Situation

Events have to survive a restart of any part. A service that saves data and then sends an event can stop between the two steps, and the event would be lost.

## Decision

**Kafka** carries all events and the queue of generation jobs. Each sending service has one topic.

A change and its event are saved in the same database transaction. A background task reads this **outbox** and sends the events. Each listener stores the ids it has handled, so a repeated event has no second effect. An event that cannot be handled moves to a dead-letter topic.

The outbox is written in the project as a small shared library.

## Alternatives

- **RabbitMQ.** The lab's suggestion, and simpler for plain queues. It does not normally keep messages after delivery, while Kafka can replay them, for example to several copies that each need every event.
- **Sending directly after saving.** Less code, but events can be lost.
- **Reading the database log with Debezium.** No outbox task, but one more system to run.
- **One topic per event type.** Easy to filter, but related events could arrive in the wrong order.

## Consequences

- An event is sent at least once, and every listener has to handle repeats.
- Events about one object keep their order, because they share a key.
- While Kafka is down, events wait in the outbox and users can go on working.
- There is one broker in the local system, so Kafka itself is not redundant there.
