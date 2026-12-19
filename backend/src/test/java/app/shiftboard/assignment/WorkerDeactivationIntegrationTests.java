package app.shiftboard.assignment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import app.shiftboard.IntegrationTest;
import app.shiftboard.TestData;
import app.shiftboard.identity.Role;
import app.shiftboard.identity.TokenPair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * What a worker's shifts and waitlist places become when the agency takes them out of its pool.
 */
class WorkerDeactivationIntegrationTests extends IntegrationTest {

    static final Instant IN_THREE_DAYS = Instant.now().plus(Duration.ofDays(3)).truncatedTo(ChronoUnit.SECONDS);

    TestData.Agency agency;

    TokenPair dispatcher;

    UUID clientId;

    UUID locationId;

    @BeforeEach
    void createAgencyWithTheWaitlistOn() {
        agency = data.agency("Donau Personal");
        dispatcher = login(data.account(agency, Role.DISPATCHER), DASHBOARD);
        clientId = data.client(agency, "Nordlicht Logistik");
        locationId = data.location(agency, clientId, "Zentrallager Linz", "Hafenstraße 12, 4020 Linz");
        client.put().uri("/api/v1/agency/settings")
                .headers(headers -> headers.setBearerAuth(
                        login(data.account(agency, Role.ADMIN), DASHBOARD).accessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("autoConfirm", false, "cancellationDeadlineHours", 24, "waitlist", true))
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void freesTheirUpcomingSpotsForTheWaitlistAndTellsThem() {
        var worker = activeWorker();
        var waiting = activeWorker();
        var confirmed = publish("Staplerfahrer:in", IN_THREE_DAYS, 1);
        var pending = publish("Kommissionierung", IN_THREE_DAYS.plus(Duration.ofDays(1)), 2);
        claim(confirmed, worker);
        approve(confirmed, worker);
        claim(pending, worker);
        post("/api/v1/worker/shifts/" + confirmed + "/waitlist", waiting).expectStatus().isCreated();

        deactivate(worker);

        assertThat(status(confirmed, worker)).isEqualTo("CANCELLED");
        assertThat(status(confirmed, waiting)).as("first in line moves up").isEqualTo("PENDING");
        assertThat(takenSlots(confirmed)).isEqualTo(1);
        assertThat(status(pending, worker)).isEqualTo("CANCELLED");
        assertThat(takenSlots(pending)).isZero();
        assertThat(events.all()).contains(new AssignmentCancelled(
                agency.id(), assignmentId(confirmed, worker), confirmed, workerId(worker),
                AssignmentCancelled.Cause.REMOVED));
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(jdbc
                .sql("""
                        select count(*) from message m join conversation c on c.id = m.conversation_id
                        where c.worker_id = ? and m.event = 'REMOVED_BY_AGENCY'
                        """)
                .param(workerId(worker)).query(Integer.class).single()).isEqualTo(2));
    }

    @Test
    void takesThemOffTheWaitlist() {
        var shiftId = publish("Staplerfahrer:in", IN_THREE_DAYS, 1);
        claim(shiftId, activeWorker());
        var worker = activeWorker();
        post("/api/v1/worker/shifts/" + shiftId + "/waitlist", worker).expectStatus().isCreated();
        var entryId = assignmentId(shiftId, worker);

        deactivate(worker);

        assertThat(status(shiftId, worker)).isNull();
        assertThat(takenSlots(shiftId)).isEqualTo(1);
        assertThat(events.all()).contains(new WaitlistEntryRemoved(
                agency.id(), entryId, shiftId, workerId(worker), WaitlistEntryRemoved.Cause.REMOVED));
    }

    @Test
    void leavesStartedShiftsAndOtherWorkersAlone() {
        var worker = activeWorker();
        var colleague = activeWorker();
        var started = publish("Staplerfahrer:in", IN_THREE_DAYS, 2);
        claim(started, worker);
        approve(started, worker);
        var upcoming = publish("Kommissionierung", IN_THREE_DAYS.plus(Duration.ofDays(1)), 2);
        claim(upcoming, colleague);
        var anHourAgo = Timestamp.from(Instant.now().minus(Duration.ofHours(1)));
        jdbc.sql("update shift set starts_at = ? where id = ?").params(anHourAgo, started).update();
        jdbc.sql("update assignment set starts_at = ? where shift_id = ?").params(anHourAgo, started).update();

        deactivate(worker);

        assertThat(status(started, worker)).isEqualTo("CONFIRMED");
        assertThat(takenSlots(started)).isEqualTo(1);
        assertThat(status(upcoming, colleague)).isEqualTo("PENDING");
    }

    // --- helpers ----------------------------------------------------------------------------

    TokenPair activeWorker() {
        var tokens = signUp(agency.signupCode(), TestData.email());
        post("/api/v1/workers/" + workerId(tokens) + "/approve", dispatcher).expectStatus().isOk();
        return tokens;
    }

    UUID publish(String title, Instant startsAt, int slots) {
        var created = post("/api/v1/shifts", dispatcher, Map.of(
                "clientId", clientId, "locationId", locationId, "title", title,
                "startsAt", startsAt.toString(), "endsAt", startsAt.plus(Duration.ofHours(8)).toString(),
                "hourlyRateCents", 1650, "slots", slots, "publish", true))
                .expectStatus().isCreated()
                .expectBody(Map.class).returnResult().getResponseBody();
        return UUID.fromString((String) created.get("id"));
    }

    void claim(UUID shiftId, TokenPair worker) {
        post("/api/v1/worker/shifts/" + shiftId + "/claim", worker).expectStatus().isCreated();
    }

    void approve(UUID shiftId, TokenPair worker) {
        post("/api/v1/shifts/" + shiftId + "/assignments/" + assignmentId(shiftId, worker) + "/approve", dispatcher)
                .expectStatus().isOk();
    }

    void deactivate(TokenPair worker) {
        post("/api/v1/workers/" + workerId(worker) + "/deactivate", dispatcher).expectStatus().isOk();
    }

    UUID assignmentId(UUID shiftId, TokenPair worker) {
        return jdbc.sql("select id from assignment where shift_id = ? and worker_id = ?")
                .params(shiftId, workerId(worker)).query(UUID.class).single();
    }

    String status(UUID shiftId, TokenPair worker) {
        return jdbc.sql("select status from assignment where shift_id = ? and worker_id = ?")
                .params(shiftId, workerId(worker)).query(String.class).optional().orElse(null);
    }

    int takenSlots(UUID shiftId) {
        return jdbc.sql("select taken_slots from shift where id = ?").param(shiftId).query(Integer.class).single();
    }
}
