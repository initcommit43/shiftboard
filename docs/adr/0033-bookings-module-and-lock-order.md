# 0033: One bookings module owns slots, worker locks and the lock order

Status: accepted (2026-12-16)

## Context

[ADR 0008](0008-overbooking-protection.md) keeps a shift from being overbooked with a version check on the shift and a unique constraint on (shift, worker), and states that correctness comes from the database rather than from application-level locks. Later slices added more. Workers are not booked for overlapping shifts (`assignment_no_overlap`), and the waitlist moves workers up in the same transaction that frees a spot ([ADR 0029](0029-waitlist.md)). Changing a shift's time moves the bookings of its workers ([ADR 0026](0026-editing-shifts.md)).

To make those changes safe under concurrency, the code took on a transaction-scoped Postgres advisory lock per worker, a shared lock on the shift while joining a waitlist, and a fixed order in which locks are taken. That protocol was written out again in five classes, and the two concurrency fixes after slice 6 each had to touch four of them.

## Decision

- **One module, `Bookings` in `assignment`, makes every change that takes, frees or moves a spot:** claim, join the waitlist, drop out, reject, remove, follow a shift change, fill from the waitlist. Services and listeners name the change; they don't touch slot counts, worker locks or constraint names.
- **One lock order for all of them:** first the shift (its slot count written, or a shared lock), then the bookings of the workers involved (advisory locks, in id order), then the overlap check and the assignment, written right away so the constraints catch what the checks missed.
- **Application-level locks are part of the design.** The advisory lock per worker serializes bookings of one worker across shifts, which no row lock covers. Advisory locks are held by the database, so this still holds across several instances. The version check and the constraints from ADR 0008 stay as the last line of defence.
- **Follow-ups from the shift module stay synchronous.** `ShiftChanged`, `ShiftCancelled`, `ShiftCompleted` and `ShiftSpotsAdded` are handled inside the transaction that changed the shift, not through the event publication registry ([ADR 0010](0010-reliable-domain-events.md)). This keeps the slot count and the assignments in step within one transaction.

## Consequences

- A new transition that holds or frees a spot goes into `Bookings`; it is the one place to review for races.
- This supersedes the "no application-level locks" consequence of ADR 0008. The rest of ADR 0008 stands.
- The shift and assignment modules stay coupled in both directions inside one transaction. Splitting them into separately deployed parts would need a new decision.
