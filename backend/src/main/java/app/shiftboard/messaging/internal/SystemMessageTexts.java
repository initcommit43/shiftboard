package app.shiftboard.messaging.internal;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

import app.shiftboard.agency.QualificationSummary;
import app.shiftboard.shift.ShiftChanged;
import app.shiftboard.shift.ShiftDetails;

/**
 * The text of system messages. Apps that know the event show their own, translated text; this
 * one is the fallback, and for a shift change, all they show (ADR 0026).
 */
final class SystemMessageTexts {

    // Names the day the way workers in the reference region read it.
    private static final ZoneId ZONE = ZoneId.of("Europe/Vienna");

    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("EEE, d. MMM", Locale.GERMAN).withZone(ZONE);

    private static final DateTimeFormatter DAY_AND_TIME =
            DateTimeFormatter.ofPattern("EEE, d. MMM, HH:mm", Locale.GERMAN).withZone(ZONE);

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN).withZone(ZONE);

    private SystemMessageTexts() {
    }

    static String of(SystemEvent event, ShiftDetails shift) {
        var shiftName = "„" + shift.title() + "“ am " + DAY.format(shift.startsAt());
        return switch (event) {
            case CLAIM_CONFIRMED -> "Deine Schicht " + shiftName + " ist bestätigt.";
            case CLAIM_REJECTED -> "Deine Anfrage für " + shiftName + " wurde abgelehnt.";
            case CLAIM_CANCELLED_BY_WORKER -> "Du hast " + shiftName + " abgesagt.";
            case REMOVED_BY_AGENCY -> "Die Agentur hat dich aus " + shiftName + " genommen.";
            case SHIFT_CANCELLED -> "Die Schicht " + shiftName + " wurde abgesagt.";
            case WAITLIST_MOVED_UP -> "Du bist von der Warteliste für " + shiftName
                    + " nachgerückt. Deine Anfrage wartet auf die Bestätigung der Agentur.";
            case WAITLIST_MOVED_UP_CONFIRMED -> "Du bist von der Warteliste für " + shiftName
                    + " nachgerückt. Deine Schicht ist bestätigt.";
            case WAITLIST_REMOVED_BY_AGENCY -> "Die Agentur hat dich von der Warteliste für " + shiftName
                    + " genommen.";
            case WAITLIST_SKIPPED -> "Für " + shiftName + " ist ein Platz frei geworden, aber du hast zur selben"
                    + " Zeit schon eine Schicht. Du bist nicht mehr auf der Warteliste.";
            case SHIFT_CHANGED -> throw new IllegalArgumentException("A shift change brings its own text");
        };
    }

    /** Such as "Die Agentur hat „Lager“ geändert. Zeit: Do., 22. Okt., 08:00 – 16:00. Stundenlohn: 17,00 €." */
    static String change(Set<ShiftChanged.Change> changes, ShiftDetails shift) {
        var text = new StringBuilder("Die Agentur hat „").append(shift.title()).append("“ geändert.");
        // In the order of the shift form.
        for (var change : ShiftChanged.Change.values()) {
            if (!changes.contains(change)) {
                continue;
            }
            text.append(' ').append(switch (change) {
                case TIME -> "Zeit: " + timeText(shift) + ".";
                case CLIENT -> "Kunde: " + shift.client().name() + ".";
                case LOCATION -> "Einsatzort: " + shift.location().name() + ", " + shift.location().address() + ".";
                case TITLE -> "Neuer Titel.";
                case DESCRIPTION -> shift.description() == null
                        ? "Die Beschreibung wurde entfernt."
                        : "Beschreibung: " + shift.description();
                case PAY -> "Stundenlohn: " + euros(shift.hourlyRateCents()) + ".";
                case QUALIFICATIONS -> shift.qualifications().isEmpty()
                        ? "Keine Qualifikationen mehr nötig."
                        : "Qualifikationen: " + String.join(", ",
                                shift.qualifications().stream().map(QualificationSummary::name).toList()) + ".";
            });
        }
        return text.toString();
    }

    private static String timeText(ShiftDetails shift) {
        var sameDay = DAY.format(shift.startsAt()).equals(DAY.format(shift.endsAt()));
        var end = (sameDay ? TIME : DAY_AND_TIME).format(shift.endsAt());
        return DAY_AND_TIME.format(shift.startsAt()) + " – " + (shift.endIsEstimate() ? "ca. " : "") + end;
    }

    /** Such as "17,00 €", with a plain space: the currency format puts a no-break one there. */
    private static String euros(int cents) {
        var format = NumberFormat.getNumberInstance(Locale.GERMANY);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(BigDecimal.valueOf(cents, 2)) + " €";
    }
}
