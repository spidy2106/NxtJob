# Connect your own Google account

## 1. Create a test client

1. In [Google Cloud](https://console.cloud.google.com/) create or select a project for NxtJob. Enable the [Gmail API](https://console.cloud.google.com/apis/library/gmail.googleapis.com).
2. In Google Auth Platform, set branding, support email and developer contact. For a personal Gmail address choose External and keep the app in Testing. Add the exact Gmail address under Audience → Test users.
3. Under Data Access add openid, email and https://www.googleapis.com/auth/gmail.readonly. NxtJob asks separately for identity and mailbox access.
4. Under Clients create a Web application. Add this exact authorized redirect URI without a trailing slash.

```
http://127.0.0.1:5173/api/google/callback
```

5. Save the web client ID and secret locally. Do not send the secret in chat, expose it in React or commit it to Git. The Gmail connection inside ChatGPT does not give NxtJob its own credentials.

## 2. Start the local test

From backend run the following commands on macOS. The script asks for the client ID and secret and generates a random encryption key. It will not replace existing Google settings. If you use .env.example instead, fill out the Google variables yourself and generate GOOGLE_TOKEN_KEY using openssl rand -hex 32. Keep it stable for persistent databases.

```sh
bash setup-google.sh
sh mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

From frontend, in a second terminal run npm ci and npm run dev. Use http://127.0.0.1:5173 exactly. Vite proxies the callback to Spring. Avoid switching hostnames mid-flow because the session cookie binds the callback to the browser. If the port is taken, free it before launching.

Use the demo profile only on a private computer. For testing with a real mailbox, create your own local account with a strong password using invitation LOCAL-DEMO. Save Preferences. Avoid linking a real mailbox to the shared seeded demo account. The demo database is temporary. Unlink before stopping it or remove the grant at https://myaccount.google.com/connections afterwards.

## 3. Connect and test

1. Sign in with your NxtJob password. Open Gmail in the top bar and select Link Google account. Approve identity only. The verified Google subject is paired with the current account. Later, Continue with Google signs in to that account. New visitors still need an invitation and a local account.
2. Select Connect Gmail and choose the same Google account. Read the disclosure before granting access. Google grants read-only access to the mailbox, broader than the application's query.
3. Select Sync now. Automatic sync runs every five minutes by default while Spring is running. Use the refresh icon to update the feed. Gmail imports do not need a Gmail app password, OpenAI key or POLL_ENABLED=true. Leave that last flag false so the separate shared IMAP workflow stays off.
4. Inspect the Google panel for counts and errors. External projects in Testing can need renewed Gmail consent after seven days. If access expires, disconnect and link again. Disconnect deletes the existing Google imports including bookmarks. An unsuccessful remote revocation can be completed at https://myaccount.google.com/connections.

## Behavior and boundaries

The server requests Inbox messages from the last seven days from jobalerts-noreply@linkedin.com and jobs-noreply@linkedin.com. It processes at most 25 unseen messages per pass. Ordinary self-sent test emails are excluded. The sender filter is not proof of authenticity. A local parser looks for numeric LinkedIn job links with nearby company and location text, or labeled plain-text listings. Other templates may be skipped or parsed incorrectly. Source links use a fixed LinkedIn host. No external links from messages are fetched. No Google email content goes to OpenAI. Scores use title, role, location and keyword overlap at import time. The legacy IMAP pipeline is separate. This version imports into the dashboard only and does not send notifications for these private imports.

Stored data includes Google subject and verified email, encrypted refresh token for Gmail, receipt IDs with timestamps for up to about nine days, and user-specific extracted job fields, scores and bookmarks until disconnect. Raw email bodies are processed in memory. Do not log request query strings or provider tokens. Disconnection attempts to revoke the Google grant, which can affect other scopes in the same Google project.

## Persistent setup and release

Use the MySQL instructions in README.md. When updating an existing installation, run backend/google.sql on a reviewed backup copy after the original schema migration. For a fresh development database you can initialize with DDL_MODE=update. Keep the encryption key outside the database. Use a single scheduler instance for now.

For Vercel use the example rewrite in frontend and a separately hosted HTTPS Spring backend. Register the real frontend callback URL and set GOOGLE_REDIRECT_URI to that exact HTTPS URL. Preserve the session cookie and query parameters at the proxy. Do not use the demo profile on public hosts. Before inviting external users, verify the use case against Google's Workspace data policy, complete applicable restricted-scope verification and security assessment, and publish privacy and retention terms.

References: https://developers.google.com/identity/protocols/oauth2/web-server and https://developers.google.com/workspace/gmail/api/auth/scopes
