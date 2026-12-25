# content-service

Curriculum, lessons, files, search, and who may open which lesson.

| | |
|---|---|
| Port | 8082 |
| Health | http://localhost:8082/actuator/health |

Run it alone, from the root of the repository:

```bash
./gradlew publishLibraries                 # once, and after a change in libs/
./gradlew -p services/content-service bootRun
```
