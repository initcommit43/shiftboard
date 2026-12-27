# Changelog

Notable changes per slice. One version tag per completed slice during the MVP.

## v0.11.0 (2026-12-27): slice 9, account deletion and privacy

### Added

- Workers delete their account in the app after confirming with their password, whatever their status. Login, personal data and conversation are gone at once, spots on upcoming shifts become free, and past shifts stay without the name (ADR 0036). While hours are not approved yet, the deletion is refused.
- Dispatchers delete an active or inactive worker on request, with the same result. If open hours are in the way, the dialog says so and leads to them.
- The app has a privacy notice in German and English, on the signup form and in the profile: what is stored and why, who sees it, and how to delete the account. The agency's address and contact are placeholders, and the text needs a legal check before real use.
- Dispatchers see the worker pool on the new "Mitarbeiter:innen" page and deactivate or reactivate workers. Deactivating ends their spots, requests and waitlist places on shifts that have not started; reactivating does not bring them back (ADR 0035).
- Dispatchers add and change clients and their locations. "Kunden" is now in the navigation with the client portal switched off too.
- The whole API is rate limited: login, signup, setup links and sessions per client address, everything else per user. A limited request gets a 429 with `Retry-After` (ADR 0034).

### Changed

- After too many failed logins, one attempt is free again every 3 minutes instead of all five after 15 minutes.

### Fixed

- A deactivated client user, or one whose agency switched the portal off, kept access for up to 15 minutes. It now ends with the next request.
- Clients saw nobody on a completed shift. The portal now names the workers who worked on it.
- Message texts were stored a second time in the event log, out of reach of the deletion. They are no longer written there, and a migration removes the existing ones.

## v0.10.0 (2026-12-17): slice 8.2, client portal staff requests

### Added

- Clients request staff in the portal: location, role, date, start and end ("ca." for an estimated end, an end before the start means the next day), number of people and notes. They see each request's status, a link to the shift once it is published and the reason when it was declined, and withdraw a request while it is open.
- Dispatchers see the open requests with a count in the navigation, and the accepted, declined and withdrawn ones on their own tabs. "Als Schicht anlegen" opens the new-shift form filled in from the request, and the dispatcher adds the rate; declining needs a reason. A request withdrawn in the meantime creates no shift.
- Dispatchers handle requests that arrived before the portal was switched off.
- The dashboard header shows the logged-in user's name.
- Demo data has five staff requests from the demo client: two open, one turned into a shift, one declined and one withdrawn.

### Changed

- Demo data is in English; names and addresses stay Austrian.
- The API says why a claim was cancelled (`cancelCause`) and whether a shift can still be edited or cancelled (`canEdit`, `canCancel`). The dashboard and the app use these instead of working it out themselves. `cancelledBy` stays for installed app versions.
- Every change of a booked spot (claim, move up, drop-out, removal, shift change) goes through one bookings module with one lock order (ADR 0033).

### Fixed

- A worker removed from a shift that was cancelled later was told in the app that the shift was cancelled, instead of that they were removed.
- The shift and staff request tables no longer run past the edge of the page.

## v0.9.0 (2026-10-30): slice 8.1, client portal access and shifts

### Added

- Admins switch on the client portal under the dashboard settings; it is off by default (ADR 0032).
- Dispatchers add portal users to a client on the new "Kunden" page and pass on a one-time setup link that is valid for 7 days. They create a new link for someone who hasn't set a password yet, and end a user's access after a confirmation. A deactivated user can't log in or renew a session; an access token already issued runs out within 15 minutes.
- Client users set their password with the link and log in on the same login page as the agency. They land in their own portal and can't reach any agency or worker endpoint.
- The portal lists the client's upcoming and past shifts with date, times, location, status and fill status ("4 von 5", "Voll"), cancelled ones included and drafts left out. A shift's detail names the confirmed workers. Clients never see the hourly rate, contact details or requests.
- Demo data has an active and an invited client user for "Nordlicht Logistik" and a cancelled shift; the demo login is in the README.

## v0.8.0 (2026-10-30): slice 7, real-time chat

### Added

- New messages and reads reach open apps within a second through a server-sent event stream: the dashboard inbox and unread badge, and the worker's chat and badge in the app while it is in the foreground (ADR 0031). Push still covers a closed app.
- Both apps fall back to polling while the stream is down, reconnect with backoff and catch up once after a reconnect.
- System messages for the waitlist and for a changed shift now reach both apps in the API. The generated clients accept enum values they don't know yet, so a new value doesn't break an installed app (ADR 0030).

### Fixed

- The app's chat loaded its messages while hidden behind another tab, which marked them read and cleared the unread badge.
- A worker joining the waitlist at the moment a spot freed up could end up waiting while the spot stayed free.
- A worker claiming two overlapping shifts at the same moment could get an error instead of one spot.
- A full shift that had already started still offered the waitlist on the app's shift card.

## v0.7.0 (2026-10-23): slice 6, waitlist

### Added

- Workers join the waitlist of a full shift in the app and see their place in line ("Warteliste · Platz 2"), also under "Meine". Leaving is possible until the start, and joining again puts them at the back.
- When a spot frees up before the cancellation deadline, the first in line moves up automatically into a request, or is confirmed right away with auto-confirm, and gets a system message and a push. Anyone who is booked for an overlapping shift by then is skipped and told. After the deadline, everyone waiting gets a "Platz frei" push and the first to claim gets the spot (ADR 0029).
- Dispatchers see a shift's waitlist in line order on its detail page and can take a worker off it; the shift list shows how many are waiting.
- Admins switch the waitlist on or off in the workflow settings; it is off by default.
- App versions without the waitlist keep working: it is exposed as its own field, not as a new claim status.
- Demo data has a full shift with three workers waiting.

### Fixed

- Two dashboard tests that failed under load: the hours page test raced a router update, and toasts leaked from one test into the next.

## v0.6.0 (2026-10-21): slice 5, check-in/out and payroll export

### Added

- Workers check in and out of a confirmed shift in the app, from 30 minutes before the start; only the times are stored, no location. Check-out stays possible after the planned end until the agency approves the hours (ADR 0028).
- Admins switch check-in in the app on or off under "Zusatzfunktionen"; it is off by default.
- Dispatchers approve each worker's hours on the shift detail page. The form suggests the check-in times or the planned times and a 30-minute break over six hours, and shows hours and gross pay. Approved hours can be changed again.
- A "Stunden" page lists the hours of a period, open ones first, and exports the approved ones as a CSV file for payroll that opens correctly in Excel for German and Austrian users.
- A worker who checked in or has approved hours can't be marked as a no-show.
- Demo data has check-in times, open and approved hours, and a shift that starts right after seeding to try check-in.

## v0.5.0 (2026-10-21): slice 4, duplicate shifts, shift templates and editing shifts

### Added

- Dispatchers duplicate any shift, cancelled and past ones included. The new-shift form opens filled in with everything but the date; overnight shifts keep their length, and claims and messages are not copied.
- Dispatchers save a shift as a named template, from the new-shift form or a shift's detail page. Templates are shared across the agency, names are unique, and a template keeps the time of day and the length (ADR 0025).
- Dispatchers start a new shift from a template and only pick the date. A client, location or qualification that no longer exists is left empty and named in a note.
- A templates page lists the agency's templates and lets dispatchers edit, rename and delete them. Deleting a template leaves the shifts made from it as they are.
- Dispatchers edit a draft, or a published shift until it starts, even after workers claimed it (ADR 0026). Every worker holding a spot gets a system message saying what changed and a "Schicht geändert" push. Fewer spots than are taken, and a new time that would double-book a worker, are rejected.
- Demo data has five fictional shift templates, one of them overnight.

## v0.4.0 (2026-10-21): slice 3, messaging and notifications

### Added

- Workers message their agency in the app's "Nachrichten" tab, optionally about a shift, with an unread count on the tab.
- Dispatchers answer every worker from one shared inbox in the dashboard, with unread counts per conversation and in the navigation.
- Confirmations, rejections, removals, drop-outs and cancelled shifts appear as system messages in the worker's chat, worded in the reader's language.
- Dispatchers send a message to all confirmed workers of a shift at once.
- Push notifications for a new shift, a decision on a claim, a removal, a cancelled shift and messages from the agency. Tapping one opens the shift or the chat. Push is off until a Firebase project is configured; until then the backend only logs (ADR 0024).
- Workers pause new-shift notifications on the new "Profil" tab; decisions, cancellations and messages still arrive.
- Admins switch on a WhatsApp button for the shift's contact person, shown next to the call button in the app.

## v0.3.0 (2026-10-17): slice 2, approve, reject and cancel

### Added

- A shift detail page in the dashboard with the open requests oldest first, the staffed workers and the history of every claim.
- Dispatchers approve or reject requests, remove a confirmed worker with a reason the worker does not see, and cancel a whole shift with all its claims.
- Shifts complete on their own after they end: confirmed claims become worked, undecided requests are rejected. Dispatchers mark no-shows on a list of past shifts.
- Workers drop out of a shift in the app until the agency's cancellation deadline. After it, the shift points them to the contact person. "Meine Schichten" says who cancelled a claim.
- Admins set auto-confirm and the cancellation deadline (default 24 hours) on the settings page; dispatchers see them read-only.
- Background jobs run with `@Scheduled` and ShedLock (ADR 0023).

## v0.2.0 (2026-10-17): slice 1, create, see and claim a shift

### Added

- Dispatchers create a shift for a client and location in the dashboard, published right away or saved as a draft, and publish drafts later.
- The dashboard lists the upcoming shifts with their status and taken vs. total spots.
- Workers see the agency's upcoming shifts in the app as cards with date and time, place, estimated pay and spots left; full shifts stay in the list, marked as full.
- Workers open a shift for its description, requirements and contact person, open the address in a maps app and call the contact.
- Workers request a spot on a shift from its detail after confirming in a sheet; the spot is held while the agency decides. Full shifts, double requests, started shifts and overlaps are explained.
- Workers see the shifts they requested under "Meine Schichten" with the status of each request.

## v0.1.0 (2026-10-13): slice 0, skeleton, signup and login

### Added

- Monorepo with a Spring Boot backend, a Flutter worker app, a React dashboard, an OpenAPI contract with generated Dart and TypeScript clients, and design tokens generated into both frontends.
- Local stack with one command (`docker compose up`), including fictional demo data.
- CI per folder with path filters.
- Workers sign up through an agency's invitation link or code and wait for approval. The signup asks for name, date of birth, email, phone and password.
- Dispatchers approve or reject pending signups in the dashboard.
- Login and logout with email and password: workers in the app, dispatchers and admins in the dashboard.
