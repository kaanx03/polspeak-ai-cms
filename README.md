# PolSpeak

PolSpeak is a content management system for English teachers. Teachers create interactive, CEFR-levelled lessons (A1–C2) and manage students, groups, homework, schedules and messages. The core feature is AI-assisted lesson generation. It works with a built-in fake AI provider, so it needs no key.

It is a university project for two courses:

- **IT Project: Advanced Concepts of Algorithmics and Software Development.** Topic: *Custom CMS with AI-Driven Content Generation*.
- **Programming Web Applications Based on Microservices.** A Spring Boot microservice backend.

**Documentation:** start at [docs](docs/README.md), or go to the [concept](docs/product/concept.md), [requirements](docs/product/functional-requirements.md), [architecture](docs/architecture/overview.md), [decision records](docs/adr/README.md) or [roadmap](docs/roadmap.md).

## Run the whole system

You need [Docker](https://www.docker.com) with about 4 GB of memory.

```bash
infra/start.sh
```

Open http://localhost:8080 and sign in as `teacher@polspeak.local` with the `DEMO_PASSWORD` from `.env`. The script creates `.env` with random secrets, builds the images and starts all parts. The first run downloads the build tools and libraries and takes several minutes.

| Command | What it does |
|---|---|
| `docker compose ps` | Shows all parts and their health |
| `docker compose logs -f content-service` | Follows the log of one service |
| `docker compose down` | Stops everything and keeps the data |

To change the port, set `GATEWAY_PORT` in `.env`. The sections below are for writing code.

## Run the frontend

You need [Node.js](https://nodejs.org) 20.9 or newer, and the [backend](#run-the-backend) with the gateway.

```bash
cd frontend
npm install      # first time only
npm run dev
```

Open http://localhost:3000 and sign in as `teacher@polspeak.local` with the `DEMO_PASSWORD` from `.env`.

- To look at the pages without a backend, create `frontend/.env.local` with `NEXT_PUBLIC_DEV_AUTH_BYPASS=true` and restart `npm run dev`. You are signed in as a made-up teacher, or as a student with `NEXT_PUBLIC_DEV_AUTH_ROLE=student`, and the pages are empty.
- Defaults live in [frontend/.env.development](frontend/.env.development). Override them in `frontend/.env.local` (not committed).

Other commands (run inside `frontend/`):

| Command | What it does |
|---|---|
| `npm run build` | Production build |
| `npm start` | Runs the production build |
| `npm run lint` | ESLint |
| `npm run typecheck` | TypeScript check |
| `npm run api:types` | Generates `src/lib/api/generated` again after a change in an OpenAPI file |

> **Windows:** open the terminal in the folder with its real letter case (for example `C:\Users\<you>\Desktop\PolSpeak`). A differently-cased path such as `desktop\polspeak` makes Node load React twice and `npm run build` fails.

## Run the backend

You need a JDK 25 and [Docker](https://www.docker.com). Gradle is downloaded by the wrapper.

```bash
infra/create-env.sh                        # first time only: .env with random secrets
docker compose -f compose.yaml -f compose.dev.yaml up -d --wait postgres redis kafka
./gradlew publishLibraries                 # first time, and after a change in libs/
./gradlew publishContracts                 # the same after a change in contracts/, needed by tests
./gradlew -p services/user-service bootRun
curl http://localhost:8081/actuator/health
```

Each service has its own README with its port and settings. The [roadmap](docs/roadmap.md) shows which services are finished.

| Command | What it does |
|---|---|
| `./gradlew build` | Builds and tests all services and libraries |
| `./gradlew -p services/user-service build` | The same for one service |
| `./gradlew spotlessApply` | Formats the Java code |

A full build runs several Gradle workers. `--max-workers=2` reduces the memory it needs.

## Browser tests

They play the main path as a teacher and a student. The whole system must be running, with the fake AI provider and the demo data.

```bash
cd e2e
npm install
npx playwright install chromium            # first time; or set BROWSER_CHANNEL=chrome to use Chrome
npm test
```

`BASE_URL` chooses another address than http://localhost:3000, for example `BASE_URL=http://localhost:8080` for the system in containers.

Wait 15 minutes before running them again. The outage test leaves a request that fails until then, and a teacher can request 10 drafts in 5 minutes. Many runs in one day use up the AI budget of the demonstration teacher. Set larger limits in the environment before starting, for example `AI_BUDGET_DAILYUNITS=2000000000` and `AI_JOBLIMIT_JOBS=100`.

## Project layout

```
services/          one Spring Boot service per folder, each with its own build
libs/              small technical libraries shared by the services
gradle/            library versions and shared build rules
infra/             start script and set-up of the infrastructure containers
frontend/          Next.js 16 + React 19 + TypeScript + Tailwind CSS (all pages are done)
  src/app/         pages
  src/components/  shared components
  src/lib/api/     API client; its types are generated from the OpenAPI files of the services
e2e/               browser tests with Playwright
docs/product/      concept, user journeys, use cases, requirements
docs/architecture/ how the system is built
docs/adr/          decision records
docs/courses/      course requirements and instructions
docs/roadmap.md    order of work
```

## License

[MIT](LICENSE)
