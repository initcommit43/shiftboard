package app.shiftboard.messaging.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import app.shiftboard.client.LocationDetails;
import app.shiftboard.identity.StaffContact;
import app.shiftboard.shift.ShiftChanged.Change;
import app.shiftboard.shift.ShiftDetails;
import org.junit.jupiter.api.Test;

class SystemMessageTextsTests {

    // 08:00 in Vienna.
    private static final Instant START = Instant.parse("2026-11-02T07:00:00Z");

    @Test
    void namesTheShiftAndItsDay() {
        assertThat(SystemMessageTexts.of(SystemEvent.CLAIM_CONFIRMED, shift(START.plus(Duration.ofHours(8)))))
                .isEqualTo("Deine Schicht „Warehouse Support“ am Mo., 2. Nov. ist bestätigt.");
    }

    @Test
    void listsTheChangesInTheOrderOfTheShiftForm() {
        var changes = EnumSet.of(Change.PAY, Change.TIME);

        var text = SystemMessageTexts.change(changes, shift(START.plus(Duration.ofHours(8))));

        assertThat(text).isEqualTo(
                "Die Agentur hat „Warehouse Support“ geändert."
                        + " Zeit: Mo., 2. Nov., 08:00 – 16:00. Stundenlohn: 16,50 €.");
    }

    @Test
    void namesTheDayOfAnEndOnAnotherDay() {
        var text = SystemMessageTexts.change(EnumSet.of(Change.TIME), shift(START.plus(Duration.ofHours(20))));

        assertThat(text).endsWith("Zeit: Mo., 2. Nov., 08:00 – Di., 3. Nov., 04:00.");
    }

    private static ShiftDetails shift(Instant endsAt) {
        return new ShiftDetails(
                UUID.randomUUID(), "Warehouse Support", null, ShiftDetails.Status.PUBLISHED,
                new ShiftDetails.Client(UUID.randomUUID(), "Northlight Logistics"),
                new LocationDetails(UUID.randomUUID(), "Central Warehouse", "12 Harbour Road"),
                START, endsAt, false, 1650, 2, 0, List.of(), new StaffContact("Alex Morgan", null));
    }
}
