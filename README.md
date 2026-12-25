# NxtJob • React and Spring Boot
See [Google setup](GOOGLE.md) for Google sign-in and private Gmail imports. The existing demo works without Google credentials.


This is a standalone development copy based on spidy2106/NxtJob at 813c2f4. No changes were pushed. The React client calls Spring Security and the database for all account and job data. No credentials go into localStorage. The original /users and /test/process routes have been removed. Do not overlay the files while retaining those controllers.

## Local demonstration

Use JDK 21 and Node 22.12+ with npm. Open two terminals at the extracted project root.

```sh
cd backend
sh mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

```sh
cd frontend
npm ci
npm run dev
```

Open http://127.0.0.1:5173. Sign in with **suvam@example.test** and **NxtJob-Demo-2026**. The local invitation code is **LOCAL-DEMO**. Only the seeded user has the nine fictional matches. New users should set their preferences first. Restarting the demo server resets the in-memory H2 database. The demo profile disables inbox polling. Never expose this profile publicly or override its data source.

To repeat browser checks, start a fresh demo backend, run npm run build and npm exec vite preview inside frontend, and run python smoke.py from the root using Python Playwright with Chromium installed. The test changes demo data and expects a clean database.

## MySQL and real accounts

Use a separate database for development. Copy backend/.env.example to backend/.env or supply server environment variables. Start the server from backend without the demo profile. For a blank development database set DDL_MODE=update for initial creation, then restore validate. For local HTTP only, set COOKIE_SECURE=false. Set a long random REGISTRATION_CODE on the server to allow invitation-based enrollment. An empty value disables new signups. The code is shared and reusable until rotated. Register with an unused email. Save preferences to enable matching on new incoming jobs.

For the original schema, back up first and review upgrade.sql on a copy. Check user and job table names, primary keys, email duplicates, character sets and constraints before migration. Existing accounts with no password are locked. Do not let a visitor claim such an account by email. After verifying the owner, an administrator can set a BCrypt password hash generated with Spring BCryptPasswordEncoder, or implement a verified reset flow. No past matches are backfilled.

Set MAIL_USER, MAIL_PASS, OPENAI_API_KEY and your filters before turning on POLL_ENABLED. Configure a single scheduler instance. The pipeline stores the score for each user before checking the notification threshold. The daily alert target is stored but the existing sender does not enforce it. The original inbox checkpoint still advances before normalization. Existing duplicate job IDs are skipped. Mail delivery and AI processing are outside the demo tests.

## Hosting

Deploy the Spring Boot service with MySQL on an HTTPS Java host. Use the frontend directory as the Vercel project root, npm run build as the build command and dist as output. Copy vercel.json.example to vercel.json and replace the example host with your actual Spring API origin. Verify Set-Cookie, session continuity, CSRF headers and logout through that origin before launch. Never put API, mail, database or invitation secrets in VITE variables. The server uses a 30-minute HttpOnly session, CSRF tokens and secure cookies by default. Use one backend instance or add shared sessions.

## Routes

GET /api/csrf returns a token. React sends it in X-CSRF-TOKEN for each write. POST /api/login takes form email and password. POST /api/register takes JSON email, password and code. POST /api/logout invalidates the session. GET /api/me, GET and PUT /api/preferences, GET /api/matches and PUT /api/matches/{id} use the authenticated account. A bookmark request sends {"saved":true}.

## Release scope

Development build. Before public use add rate limits for login and enrollment, email verification, account recovery, expiring individual invitations or SSO, monitoring and security review. The default session store is in memory. MySQL migration, live mail, OpenAI and hosted deployment require separate environment tests.
