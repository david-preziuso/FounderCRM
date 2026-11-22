# FounderCRM 2.0 redesign plan

Frontend-only. Backend, schema, auth, and API contracts stay as they are.

## What already works

- Routes under `/app`: dashboard, prospects, prospects/:id, pipeline, inbox, assistant, calendar, settings. Auth uses HttpOnly cookies and `X-Workspace-Id`.
- `ApiService` calls live endpoints for prospects, companies (list/get/create/update exist on the server; the client previously only listed), pipeline, dashboard, tasks, events, email, recommendations, and assistant chat.
- Demo data is seeded in Postgres. UI reads it through the API.
- Tests: `format.spec.ts`, `app.component.spec.ts`. Backend tests are untouched.

## Information architecture

| New label | Route | Also still works |
| --- | --- | --- |
| Home | `/app/home` | `/app/dashboard` |
| Contacts | `/app/contacts` and `/app/contacts/:id` | `/app/prospects` |
| Deals | `/app/deals` | `/app/pipeline` |
| Inbox | `/app/inbox` | unchanged |
| Calendar | `/app/calendar` | `/app/activities` |
| Ask FounderCRM | persistent drawer, plus `/app/assistant` | unchanged |
| Settings | `/app/settings` | unchanged |

## Reuse

Shell search, create-prospect dialog, recommendation accept/dismiss, CDK drag-drop, draft dialog, and task/meeting forms stay. Templates and CSS change. No mock records.

## Gaps (no new backend)

- The prospect list does not include a next task or linked opportunity. Those columns are omitted rather than invented. They appear in the contact and deal panels, which load detail endpoints.
- The assistant endpoint takes a message, not a record id. Contextual prompts are prefilled from the current page. The user still sends them.
- The calendar has daily, weekly, and monthly grids. Meetings use the existing `from` and `to` query on `GET /api/calendar/events`. Tasks come from the task list. There is no separate calendar-layout endpoint.
- Prospect list rows do not include a next task or linked opportunity, so those columns stay off the people table. Detail panels load them.
- Assistant chat accepts a message, not a record id. The drawer prefills a page-specific question and the user sends it.

## What shipped

Light shell, Home, Contacts (people table, companies tab, inspection drawer), Deals (board, table, drawer), Inbox (three panes), Calendar (day, week, month, plus a Tasks board), and the Ask FounderCRM drawer. Old routes still resolve.

One backend exception: `GET /api/search` threw `LazyInitializationException` because `open-in-view` is false and the controller read company names after the repository session closed. The search method is now `@Transactional(readOnly = true)`. The response shape is unchanged.

## Review

Impeccable CLI is not installed. The same pass was applied in code: light canvas, Inter, 6–10px radius, compact type, one primary action per row, overflow menus for delete, drawers instead of stacked cards, and responsive collapse at 1100px and 860px. Focus rings use `:focus-visible`. Motion is disabled under `prefers-reduced-motion`.

Known limits: the people table cannot show next activity or a linked deal until the list API returns them. The week calendar places events by the date prefix of the stored timestamp. The assistant drawer prefills a question and does not attach a record id.
