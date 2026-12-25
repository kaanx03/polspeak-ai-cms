# notification-service

Notifications and messages, delivered live to the browser.

| | |
|---|---|
| Port | 8084 |
| Health | http://localhost:8084/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/notification-service bootRun
```
