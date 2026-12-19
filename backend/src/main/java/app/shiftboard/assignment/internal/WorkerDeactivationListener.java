package app.shiftboard.assignment.internal;

import java.time.Instant;

import app.shiftboard.agency.TenantContext;
import app.shiftboard.worker.WorkerDeactivated;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Frees the spots and places in line of a worker who left the pool, on every shift that has not
 * started. Runs once the worker is inactive, so that they cannot claim again in between, and
 * changes each shift in a transaction of its own, which keeps to the lock order of
 * {@link Bookings}. Delivered at least once (ADR 0010); repeating it changes nothing.
 */
@Component
class WorkerDeactivationListener {

    private final AssignmentRepository assignments;

    private final Bookings bookings;

    WorkerDeactivationListener(AssignmentRepository assignments, Bookings bookings) {
        this.assignments = assignments;
        this.bookings = bookings;
    }

    // Suspends the committed transaction; without that, the changes below would join it and be lost.
    @TransactionalEventListener
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void on(WorkerDeactivated deactivated) {
        try (var _ = TenantContext.bind(deactivated.agencyId())) {
            assignments.findShiftIdsStartingAfter(deactivated.workerId(), AssignmentStatus.OPEN, Instant.now())
                    .forEach(shiftId -> bookings.withdraw(shiftId, deactivated.workerId()));
        }
    }
}
