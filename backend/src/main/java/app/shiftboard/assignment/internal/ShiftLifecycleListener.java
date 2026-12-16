package app.shiftboard.assignment.internal;

import java.time.Instant;

import app.shiftboard.assignment.AssignmentCancelled;
import app.shiftboard.assignment.AssignmentRejected;
import app.shiftboard.assignment.AssignmentShiftChanged;
import app.shiftboard.assignment.WaitlistEntryRemoved;
import app.shiftboard.shift.ShiftCancelled;
import app.shiftboard.shift.ShiftChanged;
import app.shiftboard.shift.ShiftCompleted;
import app.shiftboard.shift.ShiftSpotsAdded;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Follows the shift with its claims and its waitlist. Runs inside the transaction that changed
 * the shift, so that a shift is never cancelled or completed while its claims still hold spots,
 * and new spots go to the waitlist with the change.
 */
@Component
class ShiftLifecycleListener {

    private final AssignmentRepository assignments;

    private final Bookings bookings;

    private final ApplicationEventPublisher events;

    ShiftLifecycleListener(AssignmentRepository assignments, Bookings bookings, ApplicationEventPublisher events) {
        this.assignments = assignments;
        this.bookings = bookings;
        this.events = events;
    }

    /**
     * Cancels the claims that hold a spot and clears the waitlist. The workers on the waitlist
     * are told like those who held a spot (ADR 0029).
     */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    void on(ShiftCancelled cancelled) {
        var now = Instant.now();
        for (var assignment : assignments.findForUpdateByShiftIdAndStatusIn(
                cancelled.shiftId(), AssignmentStatus.HOLDING)) {
            assignment.cancelWithShift(now);
            events.publishEvent(new AssignmentCancelled(
                    cancelled.agencyId(), assignment.getId(), assignment.getShiftId(), assignment.getWorkerId(),
                    AssignmentCancelled.Cause.SHIFT_CANCELLED));
        }
        for (var entry : assignments.findLineForUpdate(cancelled.shiftId(), AssignmentStatus.WAITLISTED)) {
            assignments.delete(entry);
            events.publishEvent(new WaitlistEntryRemoved(
                    cancelled.agencyId(), entry.getId(), entry.getShiftId(), entry.getWorkerId(),
                    WaitlistEntryRemoved.Cause.SHIFT_CANCELLED));
        }
    }

    /** Books the workers who hold a spot for the changed shift, and tells them (ADR 0026). */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    void on(ShiftChanged changed) {
        for (var assignment : bookings.follow(changed)) {
            events.publishEvent(new AssignmentShiftChanged(
                    changed.agencyId(), assignment.getId(), assignment.getShiftId(), assignment.getWorkerId(),
                    changed.changeId(), changed.changes()));
        }
    }

    /** The new spots go to the first in line, like spots that free up (ADR 0029). */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    void on(ShiftSpotsAdded added) {
        bookings.fill(added.shiftId());
    }

    /** Completes or turns down the claims that hold a spot, and clears the waitlist without a word (ADR 0029). */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    void on(ShiftCompleted completed) {
        var now = Instant.now();
        for (var assignment : assignments.findForUpdateByShiftIdAndStatusIn(
                completed.shiftId(), AssignmentStatus.HOLDING)) {
            assignment.completeWithShift(now);
            if (assignment.getStatus() == AssignmentStatus.REJECTED) {
                events.publishEvent(new AssignmentRejected(
                        completed.agencyId(), assignment.getId(), assignment.getShiftId(), assignment.getWorkerId()));
            }
        }
        for (var entry : assignments.findLineForUpdate(completed.shiftId(), AssignmentStatus.WAITLISTED)) {
            assignments.delete(entry);
        }
    }
}
