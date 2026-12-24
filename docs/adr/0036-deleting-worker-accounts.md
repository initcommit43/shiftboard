# 0036: Deleting an account clears every module at once

Status: accepted (2026-12-23)

## Context

Deleting an account anonymizes the worker and keeps their past assignments (ADR 0017). The personal data sits in several modules: the login, the worker profile, the conversation, the push devices and the reasons the agency noted when it removed someone from a shift. The worker is told that the deletion takes effect at once, so nothing may be left over if a step fails.

## Decision

- **The personal data goes in one transaction.** The worker module deletes the login, clears the profile and publishes `WorkerDeleted`. The other modules listen inside that transaction and delete what they keep. If one fails, nothing is deleted.
- **The spots are freed after the commit**, one shift per transaction, as when a worker is deactivated (ADR 0035). The event is delivered again if that fails (ADR 0010).
- **The row stays with a deletion time and a placeholder name**, "Gelöschte:r Mitarbeiter:in". Every place that lists past shifts shows it without a rule of its own. A check constraint ties the deletion time to the cleared fields.
- **The worker's access token stops working at once.** The API looks the account up on every request of a worker, as it does for client users.
- **Open hours block the deletion.** While a shift with a confirmed spot has started and its hours are not approved, the agency still needs to know whom to pay.
- **The worker confirms with their password.** Wrong attempts are limited like failed logins.
- **A dispatcher can delete an active or inactive worker who asks for it**, with the same result and the same block for open hours. A pending signup is rejected first.

## Consequences

- A module that stores something new about a worker has to delete it on `WorkerDeleted`. A test searches every table for the worker's data after a deletion.
- Whoever writes something personal about a worker first locks them against deletion (`Workers.existsAndLock`), so that a late message cannot start a new conversation.
- Every request of a worker costs one more lookup by primary key.
- The agency loses the conversation with the worker as well.
- A claim sent in the same instant as the deletion can still get through, as with a deactivation. The dispatcher removes it on the shift.
- The placeholder name is German everywhere, also in the English app.
- Free text that dispatchers type elsewhere, such as shift notes, is not searched for names.
