<div align="center">

# shiftboard

**Short-term shifts, filled in minutes.** Staffing agencies post a shift, workers from their own pool claim it in the app, and both sides talk in one place.

[![backend](https://github.com/initcommit43/shiftboard/actions/workflows/backend.yml/badge.svg)](https://github.com/initcommit43/shiftboard/actions/workflows/backend.yml)
[![mobile](https://github.com/initcommit43/shiftboard/actions/workflows/mobile.yml/badge.svg)](https://github.com/initcommit43/shiftboard/actions/workflows/mobile.yml)
[![dashboard](https://github.com/initcommit43/shiftboard/actions/workflows/dashboard.yml/badge.svg)](https://github.com/initcommit43/shiftboard/actions/workflows/dashboard.yml)
[![api](https://github.com/initcommit43/shiftboard/actions/workflows/api.yml/badge.svg)](https://github.com/initcommit43/shiftboard/actions/workflows/api.yml)
[![Last commit](https://img.shields.io/github/last-commit/initcommit43/shiftboard)](https://github.com/initcommit43/shiftboard/commits/main)

[![Java](https://img.shields.io/badge/Java-25-E76F00?logo=openjdk&logoColor=white)](https://openjdk.org)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org)
[![Flutter](https://img.shields.io/badge/Flutter-3.47-02569B?logo=flutter&logoColor=white)](https://flutter.dev)
[![React](https://img.shields.io/badge/React-19-149ECA?logo=react&logoColor=white)](https://react.dev)
[![TypeScript](https://img.shields.io/badge/TypeScript-strict-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org)
[![OpenAPI](https://img.shields.io/badge/API-OpenAPI%203.1-6BA539?logo=openapiinitiative&logoColor=white)](api/openapi.yaml)

</div>

> **Work in progress.** The core flow works end to end and is covered by tests; the visual polish of the app and the dashboard comes next, and screenshots will follow with it.

## Why I built it

Many staffing agencies still hand out short-term shifts by SMS, several times a day. It is first come, first served, nobody knows whether a spot is still open, and the follow-up questions end up spread across calls, texts and messengers.

shiftboard puts that into one flow: a dispatcher posts a shift, workers with the app see it with pay and open spots, claim a spot, and message the agency about it. After the shift they check out, and the agency approves the hours and exports them for payroll.

## Features

- **Claim, don't text.** Workers see every open shift with date, place, estimated pay and spots left, and request a spot with one tap. The spot is held while the agency decides, or confirmed right away if the agency turns on auto-confirm.
- **Never overbooked.** Two workers tapping the last spot at the same moment can't both get it. Full shifts offer a waitlist, and the first in line moves up automatically when a spot frees up.
- **One inbox.** Workers message the agency about a shift; dispatchers answer from a shared inbox that updates live, and can message everyone on a shift at once.
- **Hours and payroll.** Workers check in and out in the app. Dispatchers approve the hours, with breaks and gross pay calculated, and export them as a CSV that opens correctly in Excel.
- **Client portal.** The agency's clients see their upcoming shifts and who is coming, and request staff that dispatchers turn into shifts with one click.

Also: shift templates and duplication, push notifications, cancellation deadlines, per-agency settings and optional modules, light and dark theme, German and English.

## How it's built

```
api/openapi.yaml ──generate──▶ Dart client ──▶ mobile/     Flutter worker app
        │                      TS client   ──▶ dashboard/  React dashboard + client portal
        ▼
   backend/  Spring Boot modular monolith ──▶ PostgreSQL
```

- **Modular monolith.** The backend is split into feature modules (shift, assignment, messaging, client portal, …) whose boundaries are verified in tests with Spring Modulith. Modules talk through domain events that are stored in the same transaction as the change, so a confirmed claim never loses its notification. ([ADR 0001](docs/adr/0001-modular-monolith.md), [ADR 0010](docs/adr/0010-reliable-domain-events.md))
- **Multi-tenant.** Every agency's data lives in one schema, separated by `agency_id` and Hibernate's `@TenantId`. A demo account of a second agency shows the isolation. ([ADR 0002](docs/adr/0002-shared-schema-multi-tenancy.md))
- **Overbooking protection.** Optimistic locking on the shift plus a unique constraint per shift and worker, tested against real PostgreSQL. ([ADR 0008](docs/adr/0008-overbooking-protection.md))
- **Contract first.** The OpenAPI spec is the single source of truth. Both clients are generated from it, and CI fails when they drift. ([ADR 0005](docs/adr/0005-contract-first-api.md))
- **Rich domain model.** Rules live in the entities (`shift.claim(...)`), not in services, and every rule has a unit test. The API has integration tests with Testcontainers.
- **One design system.** A single token source generates the Flutter theme and the dashboard's CSS variables. ([ADR 0011](docs/adr/0011-design-tokens.md))
- **Live chat** over server-sent events. ([ADR 0031](docs/adr/0031-real-time-chat.md))

Every decision that shaped the code is a short [ADR](docs/adr/), 32 so far.

| Folder | What | Technology |
|---|---|---|
| `backend/` | API and domain logic | Java 25, Spring Boot, Spring Modulith, PostgreSQL, Flyway |
| `mobile/` | Worker app for Android and iOS | Flutter, Riverpod, go_router |
| `dashboard/` | Agency dashboard and client portal | React, TypeScript, Vite, shadcn/ui, Tailwind |
| `api/` | API contract | OpenAPI 3.1, generated Dart and TypeScript clients |
| `design-tokens/` | Colors, type and spacing for both frontends | Style Dictionary |

## Run it locally

Needs Docker, Node.js 24 and Flutter 3.47.

```sh
docker compose up --build              # PostgreSQL + backend on :8080, with demo data
cd dashboard && npm ci && npm run dev  # dashboard on http://localhost:5173
cd mobile && flutter run               # worker app on an emulator or device
```

The Android emulator reaches the backend through `10.0.2.2` automatically. For a phone, add `--dart-define=API_BASE_URL=http://<your-ip>:8080/api/v1`.

All demo data is fictional, and every account uses the password `shiftboard-demo`:

| Where | Account | Role |
|---|---|---|
| Dashboard | `dispatcher1.donau@example.com` | Dispatcher of "Donau Personal" |
| Dashboard | `admin.donau@example.com` | Admin of the same agency, with settings |
| Dashboard | `dispatcher.alpen@example.com` | Dispatcher of a second agency, to see tenant isolation |
| Dashboard | `kunde.nordlicht@example.com` | Client portal of "Nordlicht Logistik" |
| App | `lena.hofer@example.com` | Active worker |
| App | `emma.koller@example.com` | Worker waiting for approval |

To sign up a new worker, tap **Sign up** in the app and enter the code `donau-demo`.

Tests, client generation and the other development commands are in [CONTRIBUTING.md](CONTRIBUTING.md#development).

## How it was made

In vertical slices: each slice is one capability built end to end, from the API contract through the backend to both frontends, and released with a [changelog](CHANGELOG.md) entry and a version tag. The workflow is in [CONTRIBUTING.md](CONTRIBUTING.md).

## Roadmap

- [x] Sign up, claim shifts, approve and cancel
- [x] Messaging and push notifications
- [x] Shift templates, duplicating and editing shifts
- [x] Check-in/out and payroll export
- [x] Waitlist
- [x] Live chat and client portal
- [ ] Visual polish of the app and the dashboard
- [ ] Ratings

## Licence

All rights reserved. The code is published for viewing only; see [LICENSE](LICENSE).
