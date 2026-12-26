# classroom-service

Students, groups, schedule, homework and lesson assignments. The API is described in [contracts/openapi.yaml](contracts/openapi.yaml).

| | |
|---|---|
| Port | 8083 |
| Health | http://localhost:8083/actuator/health |
| Database | schema and user `classroom` |
| Sends | `polspeak.classroom-events` |
| Listens to | `polspeak.lesson-events` |
| Calls | user-service (create a login), content-service (check a lesson) |

Run it alone, from the root of the repository. PostgreSQL and Kafka have to run, and discovery-server for the calls to other services.

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/classroom-service bootRun
```

## Settings

| Variable | Meaning | Default |
|---|---|---|
| `CLASSROOM_DB_PASSWORD` | Database password | required |
| `CLASSROOM_SERVICE_SECRET` | Password of the service account for direct calls | required |
| `EUREKA_URL` | Discovery server, which knows the other services | `http://localhost:8761/eureka` |
| `JWKS_URI` | Public key for checking tokens | from user-service |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka | `localhost:9092` |

## Areas

| Package | Holds |
|---|---|
| `student` | Students, groups, logins |
| `schedule` | Scheduled lessons, history, overlap detection |
| `homework` | Homework and the reminder job |
| `assignment` | Which student may open which lesson |

## Schedule

- A weekly lesson keeps its local time in its time zone, also when the clock changes.
- Overlaps are found with a sweep line over all starts and ends (`ConflictDetector`). Lessons that only touch do not overlap.
- The weekly time of a student or group appears as a lesson with source `PROFILE`. Its id is the id of the student or group, and it starts on the day the profile was created. It is changed through the profile.

## Reminders

Once an hour, one copy of the service (ShedLock) publishes `homework.due-soon` for homework that is not handed in and due the next day (UTC). Each homework is announced once for each due date.

## Calls to other services

user-service and content-service are found by name in Eureka. If one of them does not answer, only the action that needs it fails, with 503: creating a login or assigning a lesson.

## Tests

```bash
./gradlew publishContracts                                # once, and after a change in a contract
./gradlew -p services/classroom-service test             # rules, algorithms, calls to the stubs of other services
./gradlew -p services/classroom-service contractTest     # events as described in contracts/events, needs Docker
./gradlew -p services/classroom-service integrationTest  # API with PostgreSQL, needs Docker
```

Requests for Bruno are in [bruno/classroom-service](../../bruno/classroom-service). Besides the tokens, the assignment requests need `published_lesson_id`, the id of a published lesson of the teacher. The homework requests use the student profile that belongs to `student_token`.
