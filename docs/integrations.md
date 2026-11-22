# External integrations

The demo does not need any of these. Leave `AI_PROVIDER=mock` and leave the Google variables blank.

## Google Cloud

1. Create a Google Cloud project.
2. Configure the OAuth consent screen. For local development, add the Google account you will use as a test user.
3. Enable the Gmail API and the Google Calendar API.
4. Create an OAuth client of type **Web application**.
5. Add this authorized redirect URI:

   `http://localhost:8088/api/integrations/google/callback`

   If you change `PORT`, the redirect URI must use that port. The callback is served by the API, not the Angular app.

6. Export the credentials before starting the API:

```bash
export GOOGLE_CLIENT_ID=your-client-id
export GOOGLE_CLIENT_SECRET=your-client-secret
export GOOGLE_REDIRECT_URI=http://localhost:8088/api/integrations/google/callback
```

Settings offers separate connect actions for Gmail and Calendar. The start URL is `GET /api/integrations/google/start?provider=gmail` or `provider=calendar`. The API returns an authorization URL. After Google redirects back, tokens are encrypted and the browser returns to `/app/settings`.

### Scopes

Gmail:

- `https://www.googleapis.com/auth/gmail.readonly`
- `https://www.googleapis.com/auth/gmail.send`
- `https://www.googleapis.com/auth/userinfo.email`

Calendar:

- `https://www.googleapis.com/auth/calendar.events`
- `https://www.googleapis.com/auth/userinfo.email`

Gmail sync searches messages to or from known prospect addresses. It does not import mail that does not match a prospect. Send is available only after the user confirms, and only when the stored scopes include `gmail.send`. Creating a Google Calendar event also waits for confirmation.

Outlook and Microsoft Calendar are not implemented. A later provider can implement `RemoteMailbox` or `RemoteCalendar` and store a new `ProviderType` without changing the CRM tables that reference prospects and opportunities.

## OpenAI

```bash
export AI_PROVIDER=openai
export OPENAI_API_KEY=sk-...
export OPENAI_MODEL=gpt-4o-mini
```

The adapter asks for a JSON object, uses a 20 second timeout, and clips the CRM context it sends. Email and note text is treated as untrusted. If the key is missing, the API keeps the mock provider even if the provider name is `openai`. The mock provider answers from the workspace's stored prospects, deals, mail, tasks, and meetings. It does not invent a conversation that is not in the database.

The assistant does not send email, move a stage, or create an external event by itself. Those actions stay on the recommendation and draft screens, where a person confirms them.

## What was not exercised

No Google Cloud project or OpenAI key was used while building this repository. The Gmail failure path is covered by a test that stubs a 401 from the mailbox client. Live sync, live send, live calendar create, and live model calls still need the credentials above.
