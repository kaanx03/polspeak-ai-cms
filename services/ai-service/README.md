# ai-service

Lesson drafts, quality checks, editor actions, level estimate and the daily usage budget. The API is described in [openapi.yaml](contracts/openapi.yaml), the design in [AI generation](../../docs/architecture/ai-generation.md).

| | |
|---|---|
| Port | 8085 |
| Health | http://localhost:8085/actuator/health |
| Database | PostgreSQL, schema `ai` |
| Redis | Budgets and the limit on requests; without it generation answers 503 |
| Kafka | Writes `polspeak.generation-events`, reads it and `polspeak.lesson-events` |
| Calls | content-service, for the topic, similar lessons and near-duplicates |

## Run it

From the root of the repository:

```bash
infra/create-env.sh                        # once: creates .env with random secrets
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait postgres redis kafka
./gradlew publishLibraries publishContracts   # once, and after a change in libs/ or a contract
./gradlew -p services/ai-service bootRun
```

A generation needs discovery-server, user-service (for the token of this service) and content-service (for the topic and the check for near-duplicates). The client of content-service is generated from the API description that service publishes. Until they answer, the job waits and is tried again.

## The fake provider

`AI_PROVIDER=fake` is the default. It puts lessons together from a few fixed stories for each level and needs no key and no network. After several lessons for one topic it has nothing new, and the job fails because the lesson repeats an existing one. A marker in the note of a request breaks its answers on purpose. In the editor the marker goes in the source text.

| Marker | What happens |
|---|---|
| `[fake:two-correct]` | The first answer has a quiz with two correct options, the next one is good |
| `[fake:always-broken]` | Every answer is broken, so the job fails |
| `[fake:too-hard]` | Every answer is at C2, so the level check fails for easier levels |
| `[fake:down]` | The provider is unavailable, so the job is deferred |

## Real lessons with OpenRouter

Create a key with a credit limit at [openrouter.ai](https://openrouter.ai/settings/keys) and set two lines in `.env`. The other settings of the models are there too:

```bash
AI_PROVIDER=openrouter
OPENROUTER_API_KEY=your-key
```

`docker compose up -d ai-service` starts the service with them. Without a key it stops with a message. Each call costs money, and the daily budget of a teacher limits it.

`OPENROUTER_MODEL` chooses the model. It must be in the [list of models with structured outputs](https://openrouter.ai/models?supported_parameters=structured_outputs). After a change, check two more settings: the weights under `ai.budget` should have the same relation as the prices of input and output tokens, and models that always reason need `OPENROUTER_REASONING=low` instead of `none`.

`OPENROUTER_FALLBACK_MODEL` names a second model. It is asked when the first one is busy, too slow, down or sends something that is not a lesson. This makes a free model usable as the first one, because free models are often busy:

```bash
OPENROUTER_MODEL=nvidia/nemotron-3.5-super-vl:free
OPENROUTER_FALLBACK_MODEL=anthropic/claude-haiku-5.5
OPENROUTER_DATA_COLLECTION=allow
```

Providers of free models often keep the texts and train on them. The default `OPENROUTER_DATA_COLLECTION=deny` excludes such providers for both models. Use `allow` only with invented content.

The tests use simulated answers and need no key.

## Level estimate

The build downloads three files, checks their SHA-256 and packs the parts that are used. They are not part of the repository.

| Data | Source | Licence and terms |
|---|---|---|
| CEFR-J Vocabulary Profile 1.5, A1 to B2 | [Open Language Profiles](https://github.com/openlanguageprofiles/olp-en-cefrj) | Free for research and commercial use with a citation: *The CEFR-J Wordlist Version 1.5*, compiled by Yukio Tono, Tokyo University of Foreign Studies |
| Octanove Vocabulary Profile C1/C2 1.0 | [Open Language Profiles](https://github.com/openlanguageprofiles/olp-en-cefrj) | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), Octanove Labs |
| WordNet exception lists (irregular forms) | [NLTK data](https://github.com/nltk/nltk_data) | [WordNet licence](https://wordnet.princeton.edu/license-and-commercial-use), Princeton University |

## Settings

| Variable | Meaning |
|---|---|
| `AI_DB_PASSWORD` | Password of the database user `ai` |
| `AI_SERVICE_SECRET` | Secret of the service account |
| `AI_PROVIDER` | `fake` or `openrouter` |
| `OPENROUTER_API_KEY` | Key of OpenRouter, only for that provider |
| `OPENROUTER_MODEL` | Model at OpenRouter, `anthropic/claude-haiku-5.5` if not set |
| `OPENROUTER_REASONING` | How much the model reasons before it writes: `none`, `low` and more; `none` if not set |
| `OPENROUTER_FALLBACK_MODEL` | Second model, asked if the first one fails; none if not set |
| `OPENROUTER_FALLBACK_REASONING` | The same as `OPENROUTER_REASONING` for the second model |
| `OPENROUTER_DATA_COLLECTION` | `deny` (default) uses only providers that do not keep the texts, `allow` uses all |
| `AI_CALL_TIMEOUT` | How long one call to a model may take, `60s` if not set |
| `REDIS_HOST`, `REDIS_PORT`, `KAFKA_BOOTSTRAP_SERVERS` | Where Redis and Kafka are |
| `EUREKA_URL` | Discovery server, which knows the other services |
| `JWKS_URI` | Public key for checking tokens |

Budget, limits, time limits, the size of the context and the level check are under `ai` in [application.yml](src/main/resources/application.yml).

## Tests

```bash
./gradlew -p services/ai-service test              # nothing else needed
./gradlew -p services/ai-service contractTest      # events as described in contracts/events
./gradlew -p services/ai-service integrationTest   # PostgreSQL and Redis through Testcontainers
```

The [Bruno requests](../../bruno/ai-service) go through the gateway and need a topic of the teacher:

```bash
bru run ai-service --env local --env-var teacher_token=... --env-var student_token=... --env-var topic_id=...
```
