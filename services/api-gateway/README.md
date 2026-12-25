# api-gateway

The only entry point for the browser.

| | |
|---|---|
| Port | 8080 |
| Health | http://localhost:8080/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/api-gateway bootRun
```
