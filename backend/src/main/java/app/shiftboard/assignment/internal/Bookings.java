package app.shiftboard.assignment.internal;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import app.shiftboard.agency.Agencies;
import app.shiftboard.agency.TenantContext;
import app.shiftboard.assignment.AssignmentCancelled;
import app.shiftboard.assignment.AssignmentConfirmed;
import app.shiftboard.assignment.AssignmentRejected;
import app.shiftboard.assignment.ShiftClaimed;
import app.shiftboard.assignment.WaitlistEntryRemoved;
import app.shiftboard.assignment.WaitlistMovedUp;
import app.shiftboard.assignment.WaitlistSpotFree;
import app.shiftboard.shift.ShiftChanged;
import app.shiftboard.shift.Shifts;
import app.shiftboard.system.ApiException;
import app.shiftboard.system.ConflictRetry;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Every change that takes a spot of a shift, frees one or moves a worker's booking in time. A
 * pending or confirmed assignment holds a slot, and the shift counts them; this is the one place
 * that keeps the two in step and keeps a worker from being booked twice at the same time.
 *
 * <p>Every change follows the same order, so that two of them wait for each other instead of
 * deadlocking (ADR 0033):
 * <ol>
 *   <li>the shift: its slot count is written, or it is read with a shared lock;
 *   <li>the bookings of the workers involved, locked in id order;
 *   <li>the overlap check, then the assignment, written right away so that the constraints catch
 *       whatever the checks missed.
 * </ol>
 * A freed spot goes to the waitlist in the same transaction (ADR 0029). Changes that start their
 * own transaction repeat themselves when a concurrent change of the shift won.
 */
@Component
class Bookings {

    private final AssignmentRepository assignments;

    private final Shifts shifts;

    private final Agencies agencies;

    private final ApplicationEventPublisher events;

    private final TransactionTemplate transactions;

    Bookings(
            AssignmentRepository assignments, Shifts shifts, Agencies agencies, ApplicationEventPublisher events,
            TransactionTemplate transactions) {
        this.assignments = assignments;
        this.shifts = shifts;
        this.agencies = agencies;
        this.events = events;
        this.transactions = transactions;
    }

    /**
     * Claims a free spot for the worker. A worker on the waitlist of the shift claims too, and
     * their place in line becomes the claim. Every attempt reads the shift anew, so a shift that
     * filled up in the meantime is reported as full by its own rule; only lasting contention ends
     * in {@code shift_full} here.
     */
    Assignment claim(UUID shiftId, UUID workerId) {
        return ConflictRetry.run(() -> transactions.execute(_ -> claimOnce(shiftId, workerId)), Bookings::full);
    }

    private Assignment claimOnce(UUID shiftId, UUID workerId) {
        // Only the status: the place in line is loaded once it is locked, below.
        var existing = assignments.findStatus(shiftId, workerId);
        if (existing.isPresent() && existing.get() != AssignmentStatus.WAITLISTED) {
            throw alreadyClaimed();
        }
        var shift = shifts.claim(shiftId);
        assignments.lockBookings(workerId);
        if (assignments.isBooked(workerId, AssignmentStatus.HOLDING, shift.startsAt(), shift.endsAt())) {
            throw overlap();
        }
        var autoConfirm = agencies.settings().autoConfirm();
        var now = Instant.now();
        Assignment assignment;
        if (existing.isPresent()) {
            assignment = assignments.findForUpdateByShiftIdAndWorkerId(shiftId, workerId)
                    .filter(Assignment::waiting)
                    .orElseThrow(Bookings::alreadyClaimed);
            assignment.moveUp(now, autoConfirm);
        } else {
            assignment = Assignment.claim(shiftId, workerId, shift.startsAt(), shift.endsAt(), now, autoConfirm);
        }
        // The constraints back up the checks above, e.g. against a change that books the worker
        // without taking their lock.
        assignment = writeNow(assignment, Bookings::byConstraint);
        var agencyId = TenantContext.require();
        events.publishEvent(new ShiftClaimed(agencyId, assignment.getId(), shiftId, workerId));
        if (assignment.getStatus() == AssignmentStatus.CONFIRMED) {
            events.publishEvent(new AssignmentConfirmed(agencyId, assignment.getId(), shiftId, workerId));
        }
        return assignment;
    }

    /**
     * Puts the worker at the back of the waitlist of a full shift (ADR 0029). Not when they are on
     * the shift already, in any status, or booked for a shift at the same time.
     *
     * <p>The shift is read with a shared lock held until the entry is stored, so a change that
     * frees a spot at the same moment cannot slip in between: either it waits for the join and
     * then moves the new entry up, or it went first and the join sees the free spot and is
     * refused. Joins of different workers share the lock.
     */
    Assignment joinWaitlist(UUID shiftId, UUID workerId) {
        return transactions.execute(_ -> {
            var shift = shifts.findAndLock(shiftId).orElseThrow(Bookings::shiftNotFound);
            var existing = assignments.findStatus(shiftId, workerId);
            if (existing.isPresent()) {
                throw existing.get() == AssignmentStatus.WAITLISTED
                        ? AssignmentConflictException.alreadyOnWaitlist()
                        : alreadyClaimed();
            }
            var entry = Assignment.join(shift, workerId, agencies.settings().waitlist(), Instant.now());
            if (assignments.isBooked(workerId, AssignmentStatus.HOLDING, shift.startsAt(), shift.endsAt())) {
                throw overlap();
            }
            // A place in line holds no slot, so only the same worker joining at the same moment,
            // from another device, can fail here.
            return writeNow(entry, _ -> AssignmentConflictException.alreadyOnWaitlist());
        });
    }

    /** The worker drops out before the agency's cancellation deadline. */
    Assignment dropOut(UUID shiftId, UUID workerId) {
        return ConflictRetry.run(() -> transactions.execute(_ -> {
            if (shifts.find(shiftId).isEmpty()) {
                throw shiftNotFound();
            }
            var assignment = assignments.findForUpdateByShiftIdAndWorkerId(shiftId, workerId)
                    .filter(found -> !found.waiting())
                    .orElseThrow(() -> claimNotFound("The worker has not claimed this shift."));
            assignment.cancelByWorker(Instant.now(), agencies.settings().cancellationDeadline());
            return free(assignment, new AssignmentCancelled(
                    TenantContext.require(), assignment.getId(), shiftId, workerId,
                    AssignmentCancelled.Cause.WORKER));
        }), ConflictRetry::busy);
    }

    /** The agency turns a pending claim down. */
    Assignment reject(UUID shiftId, UUID assignmentId) {
        return ConflictRetry.run(() -> transactions.execute(_ -> {
            var assignment = lockClaim(shiftId, assignmentId);
            assignment.reject(Instant.now());
            return free(assignment, new AssignmentRejected(
                    TenantContext.require(), assignment.getId(), shiftId, assignment.getWorkerId()));
        }), ConflictRetry::busy);
    }

    /** The agency takes the worker off the shift, for a reason it keeps to itself. */
    Assignment remove(UUID shiftId, UUID assignmentId, String reason) {
        return ConflictRetry.run(() -> transactions.execute(_ -> {
            var assignment = lockClaim(shiftId, assignmentId);
            assignment.remove(reason, Instant.now());
            return free(assignment, new AssignmentCancelled(
                    TenantContext.require(), assignment.getId(), shiftId, assignment.getWorkerId(),
                    AssignmentCancelled.Cause.REMOVED));
        }), ConflictRetry::busy);
    }

    /**
     * Takes a worker who left the pool off the shift: a spot they hold is freed, a place in line
     * is deleted. Does nothing when they have neither by now, so it can be repeated.
     */
    void withdraw(UUID shiftId, UUID workerId) {
        ConflictRetry.run(() -> transactions.execute(_ -> {
            var found = assignments.findForUpdateByShiftIdAndWorkerId(shiftId, workerId)
                    .filter(assignment -> AssignmentStatus.OPEN.contains(assignment.getStatus()));
            if (found.isEmpty()) {
                return null;
            }
            var assignment = found.get();
            if (assignment.waiting()) {
                assignments.delete(assignment);
                events.publishEvent(new WaitlistEntryRemoved(
                        TenantContext.require(), assignment.getId(), shiftId, workerId,
                        WaitlistEntryRemoved.Cause.REMOVED));
                return null;
            }
            assignment.remove(null, Instant.now());
            return free(assignment, new AssignmentCancelled(
                    TenantContext.require(), assignment.getId(), shiftId, workerId,
                    AssignmentCancelled.Cause.REMOVED));
        }), ConflictRetry::busy);
    }

    /**
     * Follows a change of the shift, inside the transaction that wrote it. At a new time, every
     * worker who holds a spot is booked for it (ADR 0026); one who would overlap another shift
     * they hold rejects the whole change. The waitlist moves without a check: whoever overlaps by
     * then is skipped when they would move up.
     *
     * @return the claims that hold a spot, locked
     */
    @Transactional(propagation = Propagation.MANDATORY)
    List<Assignment> follow(ShiftChanged changed) {
        var holding = assignments.findForUpdateByShiftIdAndStatusIn(changed.shiftId(), AssignmentStatus.HOLDING);
        if (!changed.changes().contains(ShiftChanged.Change.TIME)) {
            return holding;
        }
        assignments.lockBookings(holding.stream().map(Assignment::getWorkerId).toList());
        for (var assignment : holding) {
            if (assignments.isBookedElsewhere(
                    assignment.getWorkerId(), assignment.getId(), AssignmentStatus.HOLDING, changed.startsAt(),
                    changed.endsAt())) {
                throw overlapAtNewTime();
            }
            assignment.reschedule(changed.startsAt(), changed.endsAt());
            writeNow(assignment, _ -> overlapAtNewTime());
        }
        for (var entry : assignments.findLineForUpdate(changed.shiftId(), AssignmentStatus.WAITLISTED)) {
            entry.reschedule(changed.startsAt(), changed.endsAt());
        }
        return holding;
    }

    /**
     * Hands the free spots of the shift to its waitlist, inside the transaction that freed or
     * added them, so that a concurrent claim cannot take a spot in between. Until the cancellation
     * deadline, the first in line moves up into each free spot; whoever is booked for a shift at
     * the same time by now is taken off the list instead, and the next one is tried. After the
     * deadline, everyone waiting is told that a spot is free. The agency setting only governs
     * joining: those already waiting move up also when the agency switched the waitlist off since.
     *
     * @throws OptimisticLockingFailureException if a concurrent change of the shift or a claim of
     *         the same worker won; the whole change can be repeated
     */
    @Transactional(propagation = Propagation.MANDATORY)
    void fill(UUID shiftId) {
        var shift = shifts.find(shiftId).orElseThrow();
        var settings = agencies.settings();
        var now = Instant.now();
        var decision = Waitlist.decide(shift, settings.cancellationDeadline(), now);
        if (decision == Waitlist.Decision.NONE) {
            return;
        }
        var line = assignments.findLineForUpdate(shiftId, AssignmentStatus.WAITLISTED);
        if (line.isEmpty()) {
            return;
        }
        var agencyId = TenantContext.require();
        if (decision == Waitlist.Decision.OFFER) {
            events.publishEvent(new WaitlistSpotFree(
                    agencyId, shiftId, line.stream().map(Assignment::getWorkerId).toList()));
            return;
        }
        assignments.lockBookings(line.stream().map(Assignment::getWorkerId).toList());
        var free = shift.freeSlots();
        for (var entry : line) {
            if (free == 0) {
                return;
            }
            if (assignments.isBooked(entry.getWorkerId(), AssignmentStatus.HOLDING, entry.getStartsAt(),
                    entry.getEndsAt())) {
                assignments.delete(entry);
                events.publishEvent(new WaitlistEntryRemoved(
                        agencyId, entry.getId(), shiftId, entry.getWorkerId(), WaitlistEntryRemoved.Cause.OVERLAP));
                continue;
            }
            shifts.claim(shiftId);
            entry.moveUp(now, settings.autoConfirm());
            // A claim of the same worker made elsewhere at the same moment fails the exclusion
            // constraint; the transaction cannot go on, and the next attempt skips the worker.
            writeNow(entry, e -> new OptimisticLockingFailureException("A concurrent claim of the first in line won", e));
            free--;
            events.publishEvent(new WaitlistMovedUp(
                    agencyId, entry.getId(), shiftId, entry.getWorkerId(),
                    entry.getStatus() == AssignmentStatus.CONFIRMED));
        }
    }

    /** Writes a claim that no longer holds a slot, frees the slot and hands it to the waitlist. */
    private Assignment free(Assignment assignment, Object event) {
        assignments.saveAndFlush(assignment);
        shifts.release(assignment.getShiftId());
        events.publishEvent(event);
        fill(assignment.getShiftId());
        return assignment;
    }

    /** The locked claim; a place on the waitlist is no claim. */
    private Assignment lockClaim(UUID shiftId, UUID assignmentId) {
        if (!shifts.exists(shiftId)) {
            throw shiftNotFound();
        }
        return assignments.findForUpdate(assignmentId, shiftId)
                .filter(found -> !found.waiting())
                .orElseThrow(() -> claimNotFound("The shift has no claim with this id."));
    }

    /** Writes the assignment right away, so that a violated constraint shows here, as {@code conflict}. */
    private Assignment writeNow(
            Assignment assignment, Function<DataIntegrityViolationException, RuntimeException> conflict) {
        try {
            return assignments.saveAndFlush(assignment);
        } catch (DataIntegrityViolationException e) {
            throw conflict.apply(e);
        }
    }

    private static RuntimeException byConstraint(DataIntegrityViolationException e) {
        var message = String.valueOf(e.getMostSpecificCause().getMessage());
        if (message.contains("assignment_shift_id_worker_id_key")) {
            return alreadyClaimed();
        }
        if (message.contains("assignment_no_overlap")) {
            return overlap();
        }
        return e;
    }

    private static ApiException alreadyClaimed() {
        return new ApiException(
                HttpStatus.CONFLICT, "shift_already_claimed", "The worker has already claimed this shift.");
    }

    private static ApiException overlap() {
        return new ApiException(
                HttpStatus.CONFLICT, "shift_overlap", "The shift overlaps another shift the worker is booked for.");
    }

    private static ApiException overlapAtNewTime() {
        return new ApiException(
                HttpStatus.CONFLICT, "shift_overlap",
                "At the new time, a worker on this shift would overlap another shift they hold.");
    }

    private static ApiException full() {
        return new ApiException(HttpStatus.CONFLICT, "shift_full", "The shift has no free slot left.");
    }

    private static ApiException shiftNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "shift_not_found", "The agency has no shift with this id.");
    }

    private static ApiException claimNotFound(String detail) {
        return new ApiException(HttpStatus.NOT_FOUND, "assignment_not_found", detail);
    }
}
