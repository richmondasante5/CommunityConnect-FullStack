# CommunityConnect 2.0

CommunityConnect is a responsive neighborhood information portal that helps residents stay informed and share local updates. Residents can find announcements, events, community contacts and waste collection schedules. Administrators manage community resources and review resident submissions.

## Features

- Resident registration and email/password login with JWT authentication and role-based access.
- Public, searchable announcements and events, plus community contacts and waste schedules.
- Resident announcement/event submission, editing, deletion and moderation-status tracking.
- OpenAI moderation of announcement and event titles and descriptions, performed by the backend only. AI-approved content is published automatically. Flagged content and submissions that cannot be checked remain pending for administrator review; moderation never automatically rejects content.
- Admin review, approval and rejection, with tools to manage all community information.
- Flyway-managed PostgreSQL schema, request validation, and responsive React dashboards.

## Technology

- **Backend:** Java 17+, Spring Boot 4, Spring MVC, Spring Security, Spring Data JPA, Flyway
- **Database:** PostgreSQL 16+
- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS
- **Authentication:** signed JWTs and BCrypt password hashing
- **Moderation:** OpenAI Moderation API (`omni-moderation-latest` by default)

## Local setup (Windows PowerShell)

Requirements: Java 17+, Node.js 20+ with npm, and Docker Desktop or a local PostgreSQL 16+ instance.

1. From the repository root, create a local environment file and edit its placeholders:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

   Set a local PostgreSQL password, a random JWT secret of at least 32 bytes, and ensure the database settings match your PostgreSQL instance. `.env` is ignored by Git; do not commit real credentials.

2. To start PostgreSQL with Docker Compose:

   ```powershell
   docker compose up -d postgres
   ```

   Alternatively, start your local PostgreSQL service and create the database/user specified by `.env`.

3. Start the backend from the repository root:

   ```powershell
   powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\run-backend.ps1
   ```

   The helper loads missing environment variables from `.env`, checks required settings and database reachability, then starts Spring Boot. Flyway applies pending migrations at startup; Hibernate validates the schema. The API listens on `http://localhost:8080`.

4. In another terminal, install and start the frontend:

   ```powershell
   Set-Location .\communityconnect-frontend
   npm install
   npm run dev
   ```

   Open `http://localhost:5173`. Vite proxies `/api` requests to the backend at `http://localhost:8080`.

## Environment variables

`.env.example` contains placeholders only. Spring Boot imports the repository-root `.env` whether started from the backend directory or the repository root.

| Variable | Purpose |
|---|---|
| `DB_NAME`, `DB_PORT` | Docker Compose PostgreSQL database name and published port |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Backend PostgreSQL connection |
| `JWT_SECRET` | Signing secret; use a random value at least 32 bytes long |
| `JWT_EXPIRATION_MS` | JWT lifetime in milliseconds (default: `3600000`) |
| `FRONTEND_ORIGIN` | Allowed browser origin (default: `http://localhost:5173`) |
| `API_KEY` | OpenAI API key; leave blank to send submissions to manual review |
| `AI_MODERATION_ENABLED` | Enables moderation when `true` (default: `true`) |
| `OPENAI_BASE_URL`, `OPENAI_MODERATION_MODEL` | Optional moderation endpoint and model overrides |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Optional first-admin bootstrap; set both before backend startup |

Use your actual OpenAI key only in the backend `.env` or deployment secret store. It is not needed by, and must not be added to, the frontend. With moderation disabled, no key configured, or an API failure, resident content remains pending for admins.

## Resident and administrator workflows

**Residents:** Register an account, then log in from the login page. Browse published community information; submit or edit announcements and events; view each submission's status under **My submissions**. AI-approved submissions publish automatically. Flagged or unchecked submissions remain private while awaiting admin review.

**Administrators:** Log in with an `ADMIN` account to open the admin workspace. Pending announcements and events appear in their respective review queues, including flagged submissions. Reviewers can approve content to publish it or reject it. The workspace also provides management for published announcements, events, contacts and waste schedules.

To bootstrap an initial administrator, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in the backend environment before startup. Bootstrap only creates the account if that email is not already registered; the password must be 12–72 characters.

## API and verification

The backend exposes `/api/auth`, `/api/announcements`, `/api/events`, `/api/contacts`, `/api/waste-schedules` and role-protected `/api/admin` endpoints. Public announcement/event listings contain published content only.

Run backend tests from `communityconnect-backend`:

```powershell
.\mvnw.cmd test
```

Tests use an isolated in-memory H2 database. Build and type-check the frontend from `communityconnect-frontend`:

```powershell
npm run build
```
