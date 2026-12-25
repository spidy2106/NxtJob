# NxtJob deployment

[Live app](https://nxtjob-preview.vercel.app) · [Health](https://nxtjob-preview.vercel.app/api/health) · [Railway service](https://railway.com/project/88d85a75-c9aa-4b51-ab78-b93beee02199/service/a39744ae-5614-4d34-ba85-8d78934d694c)

The Vercel project retains the name nxtjob-preview. It serves the live React build with /api routed to Railway. This is a new MySQL database. Local accounts and email tokens were not migrated.

## First login

Open nxtjob-api in Railway, choose the production environment and open Variables. Copy REGISTRATION_CODE privately into the Create account form. Choose a unique password, then set your preferences. The shared invitation is reusable. Clear the variable and deploy the change once you finish inviting users to disable further registrations.

## Google

In [Google Cloud Clients](https://console.cloud.google.com/auth/clients), edit your existing NxtJob web client. Add the following authorized redirect URI and keep the local one for development.

    https://nxtjob-preview.vercel.app/api/google/callback

Use the Railway variables editor for nxtjob-api to set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET from backend/.env on your Mac. Deploy the change. The hosted callback and a separate encryption key are already configured. Do not replace GOOGLE_TOKEN_KEY or upload the entire .env file. Open Gmail in the dashboard, link the Google account, then connect Gmail separately and sync. The server reads supported LinkedIn alerts from the last seven days. Shared IMAP polling stays disabled. Scheduled imports require the server to be running.

## Operations

The backend Dockerfile uses the hosted profile. MySQL connection fields reference the separate MySQL service. DDL_MODE=update bootstraps the fresh database. After reviewing the schema switch to validate and use reviewed migrations for future changes. Do not run the legacy upgrade scripts on the new database. Keep one API replica while using in-memory sessions and the in-process scheduler. Redeploys invalidate active sessions. Monitor usage in Railway, particularly before the trial ends. A sleeping or stopped service cannot guarantee five-minute polling.

The deployments are direct uploads. GitHub is unchanged. Run npm ci and npm run build in frontend and upload the contents of dist with frontend/vercel.json for Vercel. For Railway upload the backend directory to the existing nxtjob-api service. Keep local secret files out of both uploads. Before opening registration publicly, review the security, verification and rate limiting work in README.md and GOOGLE.md.
