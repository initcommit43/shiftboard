# 0037: The dashboard runs on Vercel, the backend and database on Railway

Status: accepted (2026-12-29)

## Context

Every slice so far runs on a developer machine only. To go online, the project needs a host for the dashboard, the backend and PostgreSQL, and a decision on how many environments to run. The backend limits the choice: chat streams (ADR 0031) and rate limit counters (ADR 0034) live in memory, and background jobs run on a schedule (ADR 0023), so it has to be one process that is always on.

## Decision

- **The dashboard is a static site on Vercel**, built from `dashboard/`.
- **The backend runs on Railway as one always-on instance**, built from the existing `backend/Dockerfile`. It does not scale to zero.
- **PostgreSQL runs on Railway** in the same project and is reached over the private network. Backend and database are placed in an EU region.
- **The dashboard calls the backend directly**, and the backend allows the dashboard's origin through CORS. Routing the API through a Vercel rewrite would avoid CORS, but it puts a second proxy in front of the backend for the dashboard only, which makes the client address for the rate limits harder to trust and sends every chat stream through Vercel.
- **Two environments: local and production.** No staging until there are real users or a second developer. Changes are checked by CI and locally before they are merged.
- **Secrets live in the settings of the hosts**, never in the repository.

## Consequences

- The backend needs a CORS configuration that names the allowed origins, and has to read the client address from Railway's proxy.
- Without staging, a migration first meets production data in production. Migrations stay backward compatible, and a backup is taken before a risky one.
- The backend is an ordinary container and the database plain PostgreSQL, so both can move to another host.
- A second backend instance needs the steps named in ADR 0031 and ADR 0034 first.
- Error tracking, backups and test builds of the worker app are decided separately.
