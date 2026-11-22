# Architecture

FounderCRM is a modular monolith. The Angular app in `/frontend` talks to the Spring Boot API in `/backend`. PostgreSQL is the system of record. There is no separate cache, queue, or microservice.

## Request path

The browser loads the SPA from port 4200. `frontend/proxy.conf.json` forwards `/api` to the API, so the session cookie stays on the page origin. Mutating requests send `X-FounderCRM: 1`. That header is the CSRF check for cookie authentication. Workspace scope is `X-Workspace-Id`. The id is stored in `sessionStorage` and is not a credential. If the header is missing, the API uses the caller's earliest membership.

`AuthCookieFilter` reads the HttpOnly cookie `fcrm_session`, verifies a JWT whose `kind` is `session`, and loads the user. Tokens are not stored in `localStorage`. A request for another workspace returns 403. A missing record inside the caller's workspace returns 404.

Passwords are BCrypt hashes. OAuth access and refresh tokens are encrypted with AES-GCM before they are stored. The key is SHA-256 of `APP_ENCRYPTION_KEY`. The frontend never receives those tokens.

## Packages

Backend packages under `com.foundercrm` separate auth, workspace, company, prospect, opportunity, activity, email, calendar, task, ai, dashboard, notification, integration, and search. Controllers return records, not JPA entities. Flyway migration `V1__init.sql` creates the schema. Hibernate validates it and does not alter it.

Each workspace owns its pipeline stages: New Lead, Contacted, Qualified, Meeting Scheduled, Proposal, Negotiation, Closed Won, and Closed Lost. Open pipeline value is the sum of opportunities in open stages. An open opportunity with no activity for 14 days is marked stale.

## AI

`SalesAi` is the provider boundary. `MockSalesAi` is the default. `OpenAiSalesAi` is created only when `app.ai.provider=openai` and `OPENAI_API_KEY` is set. Prompts tell the model that email and note text are untrusted, and that it must not invent interactions or claim an external action ran.

Recommendations are produced by deterministic rules over stored mail, opportunities, tasks, and events. They are deduped by `(workspace_id, dedupe_key)` and stay pending until a person accepts, dismisses, or completes them. Accepting a stage recommendation calls the same stage-change service as the board. High-impact changes are not applied by themselves. A stage suggestion is kept only when it moves an open deal forward, or when the message is a reason to mark it Closed Lost. Older, weaker signals do not recommend a backward move. A fuzzy follow-up date becomes a `CLARIFY_DATE` recommendation and is rejected unless the user supplies a due date.

## Mail and calendar

`RemoteMailbox` is implemented by `GmailClient`. `RemoteCalendar` is implemented by `GoogleCalendarClient`. Demo data uses `ProviderType.MOCK`. Sync without a connected Gmail account returns status `DEMO` and leaves the seeded threads in place. Gmail sync queries only prospect addresses, drops messages that do not match a prospect, and skips provider message ids that are already stored. A 401 or 403 from Google marks the connection expired or in error instead of failing the request with an unhandled error.

Sending requires `confirm=true` and a connected Gmail account whose scopes include `gmail.send`. Otherwise the API returns 422 `SEND_UNAVAILABLE` and does not mark a message sent. Saving a draft stores `delivery_state = DRAFT`.

Creating a calendar event also requires confirmation. With Google Calendar connected, the event is created remotely and `externalSync` is true. If Google fails, nothing is saved. Without a connection, the event is stored locally with `externalSync` false.

## Demo data

`DemoDataSeeder` runs when `app.demo.seed=true` and `alex@lumenpath.dev` does not already exist. It inserts the Lumenpath workspace, companies, prospects, opportunities, threads, activities, tasks, and meetings, then runs the recommendation engine so the briefing points at real rows. Relative dates use `America/New_York`.

## Tests

`CrmFlowTest` boots the API against the `foundercrm_test` database and walks registration, isolation, prospect edits, stage changes, recommendation acceptance, dashboard totals, tasks, demo sync, unmatched-mail filtering, and an expired Gmail token. Smaller tests cover the stage-signal detector, follow-up date parser, CSV quoting, and email matching.
