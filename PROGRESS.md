# Progress

Demo-ready MVP. The API, Angular app, and Postgres are running locally, and the demo workflow was exercised in the browser.

## Completed

- Angular 19 app with the sidebar, dashboard, prospects, pipeline, inbox, assistant, calendar, settings, auth, and onboarding
- Spring Boot 3.5 API, Flyway schema, HttpOnly session cookie, workspace isolation, and OpenAPI
- Seeded Lumenpath workspace: 10 companies, 26 prospects, 15 opportunities, 32 messages, 15 activities, 10 tasks, 5 meetings, and generated recommendations
- Mock AI recommendations, assistant answers, email analysis, and follow-up detection
- Gmail and Google Calendar clients, encrypted token storage, and confirmation before send or remote event create
- Backend tests for auth, isolation, CRUD, stage changes, dashboard totals, recommendation acceptance, email matching, and a Gmail 401
- Frontend unit tests for formatting and the app shell

## Verified

- `mvn -q -DskipTests compile` and `mvn test` (10 tests, exit 0) against `foundercrm_test` on port 5434
- `CrmFlowTest` again after the forward-only stage rule (exit 0)
- `npx ng build --configuration=development` and `npx ng test --watch=false --browsers=ChromeHeadless` (4 tests, exit 0)
- API on port 8088: demo login, prospect search, dashboard, and assistant
- Browser: Try the demo, briefing, accept Marcus Hale's follow-up, complete that task on the calendar, open Olivia Chen (Meeting Scheduled, seeded thread intact), ask "What should I focus on today?", and open the phone navigation drawer

## Not done

- Playwright is not set up. The demo path was verified in the IDE browser instead.
- Live Gmail, Google Calendar, and OpenAI were not called. No credentials were configured.
- Testcontainers cannot talk to this Docker Desktop socket (HTTP 400), so tests use the Compose database `foundercrm_test`.
- Impeccable CLI is not installed. Layout, type, contrast, empty and error states, focus, and reduced motion were applied directly.
- Dark mode is not included.

## Local notes

- Postgres host port is 5434. API port is 8088 because 8080 was already taken.
- Set `JAVA_HOME` to JDK 21 before Maven. The default `java` on this machine is not JDK 21.
- The current demo database already includes the verification edits: Northstar is in Meeting Scheduled, and the Marcus follow-up task is completed. Deleting the `foundercrm_pg` volume and restarting the API reseeds a clean workspace.
- CORS allows both `http://localhost:4200` and `http://127.0.0.1:4200`.

## Next session

1. Add a Playwright test for demo login, prospect detail, recommendation accept, and the assistant.
2. Configure Google OAuth and confirm one real sync in a test account.
3. Point `AI_PROVIDER=openai` at a key and compare one assistant answer with the mock.
