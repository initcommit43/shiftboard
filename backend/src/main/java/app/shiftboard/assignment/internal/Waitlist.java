package app.shiftboard.assignment.internal;

import java.time.Duration;
import java.time.Instant;

import app.shiftboard.shift.ShiftDetails;

/**
 * What a free spot of a shift means for its waitlist (ADR 0029). {@link Bookings#fill} acts on
 * the decision.
 */
final class Waitlist {

    private Waitlist() {
    }

    enum Decision {
        /** No spot is free, or the shift is no longer offered: it has started, ended or was called off. */
        NONE,
        /** Before the cancellation deadline: the first in line moves up. */
        MOVE_UP,
        /** After the deadline: everyone waiting is told, nobody is moved in without a say. */
        OFFER
    }

    static Decision decide(ShiftDetails shift, Duration cancellationDeadline, Instant now) {
        if (!shift.offeredAt(now) || shift.full()) {
            return Decision.NONE;
        }
        return now.isBefore(shift.startsAt().minus(cancellationDeadline)) ? Decision.MOVE_UP : Decision.OFFER;
    }
}
