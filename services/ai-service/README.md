# ai-service

Generation of lesson drafts, quality checks and usage budget.

| | |
|---|---|
| Port | 8085 |
| Health | http://localhost:8085/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/ai-service bootRun
```
