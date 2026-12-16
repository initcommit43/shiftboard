package app.shiftboard.shift;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import app.shiftboard.agency.QualificationSummary;
import app.shiftboard.client.LocationDetails;
import app.shiftboard.identity.StaffContact;

/**
 * A shift with everything a worker gets to see of it.
 *
 * <p>Whether its slots are offered follows from the status, the time and the slots; ask
 * {@link #offeredAt} and {@link #full} rather than comparing the fields.
 *
 * @param status          workers never see a draft; the agency does
 * @param hourlyRateCents gross pay per hour in euro cents
 * @param contact         the dispatcher to ask about the shift
 */
public record ShiftDetails(
        UUID id,
        String title,
        String description,
        Status status,
        Client client,
        LocationDetails location,
        Instant startsAt,
        Instant endsAt,
        boolean endIsEstimate,
        int hourlyRateCents,
        int slots,
        int takenSlots,
        List<QualificationSummary> qualifications,
        StaffContact contact) {

    /** Whether the shift offers its slots: published and not started, full or not. */
    public boolean offeredAt(Instant now) {
        return status == Status.PUBLISHED && !startedAt(now);
    }

    public boolean startedAt(Instant now) {
        return !now.isBefore(startsAt);
    }

    /** Whether every slot is taken. */
    public boolean full() {
        return freeSlots() == 0;
    }

    public int freeSlots() {
        return Math.max(slots - takenSlots, 0);
    }

    public enum Status {
        DRAFT,
        PUBLISHED,
        COMPLETED,
        CANCELLED
    }

    public record Client(UUID id, String name) {
    }
}
