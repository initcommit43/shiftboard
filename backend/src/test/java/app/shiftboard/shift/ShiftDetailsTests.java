package app.shiftboard.shift;

import static app.shiftboard.shift.ShiftDetails.Status.CANCELLED;
import static app.shiftboard.shift.ShiftDetails.Status.COMPLETED;
import static app.shiftboard.shift.ShiftDetails.Status.PUBLISHED;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import app.shiftboard.client.LocationDetails;
import app.shiftboard.identity.StaffContact;
import org.junit.jupiter.api.Test;

class ShiftDetailsTests {

    private static final Instant START = Instant.parse("2026-11-02T07:00:00Z");

    private static final Instant BEFORE = START.minusSeconds(1);

    @Test
    void aPublishedShiftIsOfferedUntilItStartsWhetherFullOrNot() {
        assertThat(shift(PUBLISHED, 2, 0).offeredAt(BEFORE)).isTrue();
        assertThat(shift(PUBLISHED, 2, 2).offeredAt(BEFORE)).isTrue();
        assertThat(shift(PUBLISHED, 2, 0).offeredAt(START)).isFalse();
    }

    @Test
    void aCancelledOrCompletedShiftIsNotOffered() {
        assertThat(shift(CANCELLED, 2, 0).offeredAt(BEFORE)).isFalse();
        assertThat(shift(COMPLETED, 2, 0).offeredAt(BEFORE)).isFalse();
    }

    @Test
    void aShiftHasStartedFromItsStart() {
        assertThat(shift(PUBLISHED, 2, 0).startedAt(BEFORE)).isFalse();
        assertThat(shift(PUBLISHED, 2, 0).startedAt(START)).isTrue();
    }

    @Test
    void aShiftIsFullWhenEverySlotIsTaken() {
        assertThat(shift(PUBLISHED, 2, 1).full()).isFalse();
        assertThat(shift(PUBLISHED, 2, 1).freeSlots()).isEqualTo(1);
        assertThat(shift(PUBLISHED, 2, 2).full()).isTrue();
        assertThat(shift(PUBLISHED, 2, 2).freeSlots()).isZero();
    }

    private static ShiftDetails shift(ShiftDetails.Status status, int slots, int takenSlots) {
        return new ShiftDetails(
                UUID.randomUUID(), "Warehouse Support", null, status,
                new ShiftDetails.Client(UUID.randomUUID(), "Northlight Logistics"),
                new LocationDetails(UUID.randomUUID(), "Central Warehouse", "12 Harbour Road"),
                START, START.plus(Duration.ofHours(8)), false, 1650, slots, takenSlots, List.of(),
                new StaffContact("Alex Morgan", null));
    }
}
