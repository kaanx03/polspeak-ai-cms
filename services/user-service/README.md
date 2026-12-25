# user-service

Accounts, sign-in, roles, tokens and invite codes.

| | |
|---|---|
| Port | 8081 |
| Health | http://localhost:8081/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/user-service bootRun
```
