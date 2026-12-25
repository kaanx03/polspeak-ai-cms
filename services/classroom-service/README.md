# classroom-service

Students, groups, schedule, homework and lesson assignments.

| | |
|---|---|
| Port | 8083 |
| Health | http://localhost:8083/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/classroom-service bootRun
```
