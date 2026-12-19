# 0035: A worker who leaves the pool loses their upcoming shifts

Status: accepted (2026-12-19)

## Context

A worker's status goes from pending to active to inactive, but until now only rejecting a signup made anyone inactive. When someone stops working for the agency, they must no longer see or claim shifts. The open question is what happens to the shifts they are already booked for, and whether the step can be undone.

## Decision

- **Dispatchers deactivate an active worker.** The API checks the status on every request of a worker, so the app shows "not active" from the next request on. They can still log in, like a rejected worker, to read why they see nothing.
- **Their upcoming bookings end.** On every shift that has not started, a confirmed spot or a request is cancelled and a waitlist place is deleted. A freed spot goes to the waitlist (ADR 0029), and the worker gets the same message and push as for any removal. Shifts that have started keep their claims, so hours can still be approved.
- **The bookings follow the status through an event.** The worker module publishes `WorkerDeactivated`; the assignment module frees the spots after the commit, one shift per transaction, through `Bookings` (ADR 0033). The event is delivered again if that fails (ADR 0010), and repeating it changes nothing.
- **Reactivating makes the worker active again**, also one whose signup was rejected. The bookings do not come back. Someone who left could otherwise never return, because their email address stays registered.

## Consequences

- Deactivating takes one step, even for a worker with many shifts, but it can leave gaps at short notice. The dashboard says so before it happens.
- A worker who was removed from a shift cannot claim that shift again after being reactivated, as after any removal (ADR 0008).
- A claim sent in the same instant as the deactivation can still get through. The shift shows it, and the dispatcher removes it there.
- Deleting an account and anonymizing its data is a separate step that is not built yet.
