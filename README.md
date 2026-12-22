# FounderCRM

Review the next action for a deal directly from the customer conversation.

FounderCRM is a database-backed CRM for early-stage founders and small B2B sales teams. The demo workspace already contains prospects, opportunities, email threads, meetings, tasks, and AI recommendations. You can review a briefing, accept a suggested stage change, create a follow-up, and ask the assistant what to do today without Google or OpenAI credentials.

**[Read the case study →](https://david-preziuso.github.io/case-studies/foundercrm/)**

**Product principles**

- The next action is the point of the product, not a complete database.
- Every AI suggestion is traceable to a real record in the workspace.
- Nothing leaves the workspace (email, calendar invites) without the founder's confirmation.
- A demo never pretends to be a real delivery.

## Features

- Home command center, Contacts, Deals, Inbox, and Calendar. Older paths such as `/app/dashboard`, `/app/prospects`, `/app/pipeline`, and `/app/activities` still open the same screens.
- Contacts with search, filters, CSV import, notes, timeline, and duplicate detection
- Kanban pipeline with drag-and-drop stage changes
- Inbox backed by seeded conversations, plus Gmail sync when credentials are configured
- AI sales assistant and recommendation cards that cite stored records
- Tasks, meetings, and follow-up reminders
- Registration, HttpOnly session cookies, and workspace isolation

## When the pipeline can change

A meeting request creates a suggested follow-up. An explicit confirmation such as “Our demo is confirmed for Thursday” can suggest moving a deal to Meeting Scheduled. The founder still decides. Stage suggestions use conservative English rules on the latest inbound message when it ends a thread. Negated or quoted phrases may be ignored and ambiguous deals are left alone.

For a contact with several open deals, name exactly one deal in the subject or current message. The app checks the message and deal again before accepting a stage change. Dismiss older suggestions created before message tracking was added and generate fresh ones. Existing workspaces keep their original seed messages.

## Stack

- Angular 19, TypeScript, Angular CDK, Tailwind CSS
- Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway, PostgreSQL 16
- Mock AI by default, with an OpenAI adapter when `AI_PROVIDER=openai`
- Gmail and Google Calendar adapters behind the same mailbox and calendar interfaces used by the demo providers

## Prerequisites

- Docker Desktop, for PostgreSQL
- JDK 21. If `mvn -version` reports a different Java, set `JAVA_HOME` to a JDK 21 installation
- Node.js 20 and npm

`docker compose up` starts PostgreSQL only. The API and the Angular app are separate processes.

## Run it locally

From the repository root:

```bash
docker compose up -d
```

Postgres is published on host port **5434** and the API defaults to port **8088**, so neither clashes with a local Postgres or another app on the usual ports.

```bash
cd backend
mvn spring-boot:run
```

In another terminal:

```bash
cd frontend
npm install
npm start
```

Open http://127.0.0.1:4200. The dev server proxies `/api` to http://127.0.0.1:8088.

### Demo login

On the sign-in page, choose **Try the demo**.

- Email: `alex@lumenpath.dev`
- Password: `demo1234`
- Workspace: Lumenpath

The first API startup with `DEMO_SEED=true` (the default) inserts the demo workspace. If that user already exists, startup does not reset the data, so later edits persist.

## Environment

Copy `.env.example` for the variable list. The API reads process environment variables. It does not load `.env` by itself. Defaults in `backend/src/main/resources/application.yml` are enough for the local demo.

| Variable | Purpose |
| --- | --- |
| `DATABASE_URL` | JDBC URL. Default `jdbc:postgresql://localhost:5434/foundercrm` |
| `DATABASE_USER` / `DATABASE_PASSWORD` | Default `foundercrm` / `foundercrm` |
| `PORT` | API port. Default `8088` |
| `JWT_SECRET` | At least 32 characters. Change this outside local development |
| `APP_ENCRYPTION_KEY` | Key material for AES-GCM encryption of OAuth tokens. Changing it makes stored tokens unreadable |
| `CORS_ORIGINS` / `FRONTEND_ORIGIN` | Browser origins. Default allows `http://localhost:4200` and `http://127.0.0.1:4200` |
| `COOKIE_SECURE` | Set `true` behind HTTPS |
| `DEMO_SEED` | `true` seeds the demo workspace when the demo user is absent |
| `AI_PROVIDER` | `mock` (default) or `openai` |
| `OPENAI_API_KEY` / `OPENAI_MODEL` | Used only when the provider is `openai` |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` / `GOOGLE_REDIRECT_URI` | Google OAuth. Redirect default `http://localhost:8088/api/integrations/google/callback` |

## Tests

Backend tests need the Compose Postgres database `foundercrm_test` on port 5434. Create it once:

```bash
docker compose exec -T postgres psql -U foundercrm -d postgres -c "CREATE DATABASE foundercrm_test"
```

Then, with `JAVA_HOME` on JDK 21:

```bash
cd backend
mvn test
```

The suite covers signal detection, follow-up date parsing, CSV quoting, email-to-prospect matching, authentication, workspace isolation, prospect and opportunity changes, recommendation acceptance, dashboard totals, task completion, demo sync, and a Gmail authorization failure. The suite runs against the `foundercrm_test` database rather than starting its own container.

Frontend unit tests:

```bash
cd frontend
npx ng test --watch=false --browsers=ChromeHeadless
```

## API docs

With the API running, open http://127.0.0.1:8088/swagger-ui.html. Health is http://127.0.0.1:8088/actuator/health.

## Gmail, Calendar, and OpenAI

See [docs/integrations.md](docs/integrations.md). The product works without those credentials. Connecting Gmail or Calendar from Settings redirects to Google only after `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` are set. Email send and remote calendar create both require an explicit confirmation, and the API refuses to pretend a message was sent when Gmail send permission is missing.

## Design

The interface aims for a calm paper-and-ink palette, one copper accent, a persistent sidebar, readable type, empty and loading and error states, visible focus, and reduced-motion support. Dark mode is not included.

## Troubleshooting

- **Port 8088 or 5434 is in use.** Change `PORT` and the Compose host port together, and point `frontend/proxy.conf.json` at the API port.
- **Maven uses the wrong Java.** `mvn -version` must report Java 21. Export `JAVA_HOME` to a JDK 21 home.
- **Demo login says the workspace is not ready.** Postgres was not reachable on the first boot, or `DEMO_SEED` was false. Start Compose, then restart the API.
- **The UI shows “Sign in required” on every page.** The session cookie is HttpOnly and is set for the API host. Use the Angular dev server so `/api` stays on port 4200. Do not call the API from a different origin without updating `CORS_ORIGINS`.
- **Search or list errors.** They are JSON `{ "error": { "code", "message" } }`. A missing `X-FounderCRM: 1` header on writes returns 403.

## Documentation

- [docs/architecture.md](docs/architecture.md)
- [docs/integrations.md](docs/integrations.md)
- [Build progress](docs/PROGRESS.md)
- [Redesign plan](docs/REDESIGN_PLAN.md)
