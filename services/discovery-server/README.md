# discovery-server

Knows which copies of which service are running.

| | |
|---|---|
| Port | 8761 |
| Health | http://localhost:8761/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/discovery-server bootRun
```
