package app.shiftboard.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import app.shiftboard.IntegrationTest;
import app.shiftboard.TestData;
import app.shiftboard.identity.Role;
import app.shiftboard.identity.TokenPair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

/** A worker's account is deleted, by themselves or by a dispatcher (ADR 0017, ADR 0036). */
class AccountDeletionIntegrationTests extends IntegrationTest {

    static final Instant IN_THREE_DAYS = Instant.now().plus(Duration.ofDays(3)).truncatedTo(ChronoUnit.SECONDS);

    TestData.Agency agency;

    TokenPair dispatcher;

    UUID clientId;

    UUID locationId;

    @BeforeEach
    void createAgency() {
        agency = data.agency("Donau Personal");
        dispatcher = login(data.account(agency, Role.DISPATCHER), DASHBOARD);
        clientId = data.client(agency, "Nordlicht Logistik");
        locationId = data.location(agency, clientId, "Zentrallager Linz", "Hafenstraße 12, 4020 Linz");
    }

    @Test
    void leavesNothingPersonalBehind() {
        var email = TestData.email();
        var phone = "+43 660 555" + UUID.randomUUID().toString().substring(0, 8);
        var request = signupRequest(email);
        request.put("firstName", "Xaveria");
        request.put("lastName", "Quendler");
        request.put("dateOfBirth", "1987-11-23");
        request.put("phone", phone);
        var worker = postSignup(agency.signupCode(), request).expectStatus().isCreated()
                .expectBody(TokenPair.class).returnResult().getResponseBody();
        var workerId = workerId(worker);
        var accountId = accountId(workerId);
        post("/api/v1/workers/" + workerId + "/approve", dispatcher).expectStatus().isOk();
        data.qualify(workerId, data.qualification(agency, "Staplerschein"));
        var pushToken = "device-" + UUID.randomUUID();
        post("/api/v1/worker/push-tokens", worker, Map.of("token", pushToken, "platform", "ANDROID"))
                .expectStatus().isNoContent();
        post("/api/v1/worker/conversation/messages", worker, Map.of("body", "Xaveria hier, bin krank."))
                .expectStatus().isCreated();
        var removedFrom = publish("Staplerfahrer:in", IN_THREE_DAYS, 1);
        claim(removedFrom, worker);
        post("/api/v1/shifts/" + removedFrom + "/assignments/" + assignmentId(removedFrom, workerId) + "/remove",
                dispatcher, Map.of("reason", "Quendler ist krank")).expectStatus().isOk();

        assertThat(rowsContaining("Quendler")).as("the search finds what is there").contains("worker", "assignment");
        assertThat(rowsContaining("Xaveria")).contains("worker", "message");

        delete(worker).expectStatus().isNoContent();

        // Every text the database holds about them, wherever it is: a new column or table that
        // keeps personal data and is not cleared shows up here.
        assertThat(rowsContaining(email)).isEmpty();
        assertThat(rowsContaining(phone)).isEmpty();
        assertThat(rowsContaining("Xaveria")).isEmpty();
        assertThat(rowsContaining("Quendler")).isEmpty();
        assertThat(rowsContaining("1987-11-23")).isEmpty();
        assertThat(rowsContaining(pushToken)).isEmpty();
        assertThat(count("worker_qualification", "worker_id", workerId)).isZero();
        assertThat(count("push_token", "worker_id", workerId)).isZero();
        assertThat(count("conversation", "worker_id", workerId)).isZero();
        assertThat(count("user_account", "id", accountId)).isZero();
        assertThat(count("refresh_token", "user_account_id", accountId)).isZero();
    }

    @Test
    void endsTheSessionAtOnceAndFreesTheEmail() {
        var email = TestData.email();
        var worker = signUp(agency.signupCode(), email);

        delete(worker).expectStatus().isNoContent();

        get("/api/v1/me", worker).expectStatus().isUnauthorized();
        expectProblem(postRefreshToken("/api/v1/auth/refresh", worker.refreshToken()), 401, "invalid_refresh_token");
        expectProblem(postLogin(email, TestData.PASSWORD, WORKER_APP), 401, "invalid_credentials");
        signUp(agency.signupCode(), email);
    }

    @Test
    void endsUpcomingShiftsWithoutStartingANewConversation() {
        var worker = activeWorker();
        var workerId = workerId(worker);
        var shiftId = publish("Staplerfahrer:in", IN_THREE_DAYS, 1);
        claim(shiftId, worker);

        delete(worker).expectStatus().isNoContent();

        assertThat(jdbc.sql("select status from assignment where shift_id = ? and worker_id = ?")
                .params(shiftId, workerId).query(String.class).single()).isEqualTo("CANCELLED");
        assertThat(jdbc.sql("select taken_slots from shift where id = ?").param(shiftId)
                .query(Integer.class).single()).isZero();
        // The cancellation would write a system message; wait until its event is dealt with.
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(jdbc.sql("""
                select count(*) from event_publication
                where serialized_event like '%' || ? || '%' and completion_date is null
                """).param(workerId.toString()).query(Integer.class).single()).isZero());
        assertThat(count("conversation", "worker_id", workerId)).isZero();
    }

    @Test
    void keepsPastShiftsUnderAPlaceholderName() {
        var worker = activeWorker();
        var workerId = workerId(worker);
        var shiftId = startedShift(worker);
        approveHours(shiftId, workerId);

        delete(worker).expectStatus().isNoContent();

        get("/api/v1/shifts/" + shiftId + "/assignments", dispatcher).expectStatus().isOk().expectBody()
                .jsonPath("$.content[0].worker.firstName").isEqualTo("Gelöschte:r")
                .jsonPath("$.content[0].worker.lastName").isEqualTo("Mitarbeiter:in")
                .jsonPath("$.content[0].worker.phone").doesNotExist()
                .jsonPath("$.content[0].status").isEqualTo("CONFIRMED");
    }

    @Test
    void isRefusedWhileHoursAreNotApproved() {
        var worker = activeWorker();
        var shiftId = startedShift(worker);

        expectProblem(delete(worker), 409, "hours_not_approved");

        get("/api/v1/me", worker).expectStatus().isOk();
        approveHours(shiftId, workerId(worker));
        delete(worker).expectStatus().isNoContent();
    }

    @Test
    void needsTheRightPassword() {
        var worker = activeWorker();

        expectProblem(post("/api/v1/worker/account/delete", worker, Map.of("password", "wrong-password")),
                400, "validation_failed")
                .jsonPath("$.errors[0].field").isEqualTo("password")
                .jsonPath("$.errors[0].code").isEqualTo("incorrect");

        get("/api/v1/me", worker).expectStatus().isOk();
        expectProblem(post("/api/v1/worker/account/delete", dispatcher, Map.of("password", TestData.PASSWORD)),
                403, "forbidden");
    }

    @Test
    void takesThemOutOfThePoolForGood() {
        var worker = activeWorker();
        var workerId = workerId(worker);

        delete(worker).expectStatus().isNoContent();

        for (var query : List.of("", "?status=INACTIVE", "?status=ACTIVE")) {
            get("/api/v1/workers" + query, dispatcher).expectStatus().isOk()
                    .expectBody().jsonPath("$.totalElements").isEqualTo(0);
        }
        expectProblem(post("/api/v1/workers/" + workerId + "/reactivate", dispatcher), 404, "worker_not_found");
    }

    @Test
    void aDispatcherDeletesAWorkerWithTheSameResult() {
        var email = TestData.email();
        var worker = signUp(agency.signupCode(), email);
        var workerId = workerId(worker);
        var accountId = accountId(workerId);
        post("/api/v1/workers/" + workerId + "/approve", dispatcher).expectStatus().isOk();
        post("/api/v1/worker/conversation/messages", worker, Map.of("body", "Bitte löscht mein Konto."))
                .expectStatus().isCreated();
        var shiftId = publish("Staplerfahrer:in", IN_THREE_DAYS, 1);
        claim(shiftId, worker);

        deleteAsAgency(workerId, dispatcher).expectStatus().isNoContent();

        get("/api/v1/me", worker).expectStatus().isUnauthorized();
        assertThat(rowsContaining(email)).isEmpty();
        assertThat(count("user_account", "id", accountId)).isZero();
        assertThat(count("conversation", "worker_id", workerId)).isZero();
        assertThat(jdbc.sql("select first_name || ' ' || last_name from worker where id = ?").param(workerId)
                .query(String.class).single()).isEqualTo("Gelöschte:r Mitarbeiter:in");
        assertThat(jdbc.sql("select taken_slots from shift where id = ?").param(shiftId)
                .query(Integer.class).single()).isZero();
        get("/api/v1/workers", dispatcher).expectStatus().isOk()
                .expectBody().jsonPath("$.totalElements").isEqualTo(0);
        expectProblem(deleteAsAgency(workerId, dispatcher), 404, "worker_not_found");
    }

    @Test
    void aDispatcherDeletesAnInactiveWorker() {
        var workerId = workerId(activeWorker());
        post("/api/v1/workers/" + workerId + "/deactivate", dispatcher).expectStatus().isOk();

        deleteAsAgency(workerId, dispatcher).expectStatus().isNoContent();

        get("/api/v1/workers?status=INACTIVE", dispatcher).expectStatus().isOk()
                .expectBody().jsonPath("$.totalElements").isEqualTo(0);
    }

    @Test
    void aDispatcherIsRefusedWhileHoursAreNotApproved() {
        var worker = activeWorker();
        var workerId = workerId(worker);
        var shiftId = startedShift(worker);

        expectProblem(deleteAsAgency(workerId, dispatcher), 409, "hours_not_approved");

        get("/api/v1/me", worker).expectStatus().isOk();
        approveHours(shiftId, workerId);
        deleteAsAgency(workerId, dispatcher).expectStatus().isNoContent();
    }

    @Test
    void aPendingSignupIsDecidedBeforeADispatcherDeletesIt() {
        var worker = signUp(agency.signupCode(), TestData.email());
        var workerId = workerId(worker);

        expectProblem(deleteAsAgency(workerId, dispatcher), 409, "worker_pending");

        get("/api/v1/me", worker).expectStatus().isOk();
        post("/api/v1/workers/" + workerId + "/reject", dispatcher).expectStatus().isOk();
        deleteAsAgency(workerId, dispatcher).expectStatus().isNoContent();
    }

    @Test
    void onlyTheWorkersOwnAgencyDeletesThem() {
        var worker = activeWorker();
        var workerId = workerId(worker);
        var otherAgency = data.agency("Alpen Personal");
        var otherDispatcher = login(data.account(otherAgency, Role.DISPATCHER), DASHBOARD);

        expectProblem(deleteAsAgency(workerId, otherDispatcher), 404, "worker_not_found");
        expectProblem(deleteAsAgency(workerId, worker), 403, "forbidden");

        get("/api/v1/me", worker).expectStatus().isOk();
        get("/api/v1/workers?status=ACTIVE", dispatcher).expectStatus().isOk()
                .expectBody().jsonPath("$.totalElements").isEqualTo(1);
    }

    // --- helpers ----------------------------------------------------------------------------

    RestTestClient.ResponseSpec delete(TokenPair worker) {
        return post("/api/v1/worker/account/delete", worker, Map.of("password", TestData.PASSWORD));
    }

    RestTestClient.ResponseSpec deleteAsAgency(UUID workerId, TokenPair tokens) {
        return client.delete().uri("/api/v1/workers/" + workerId)
                .headers(headers -> headers.setBearerAuth(tokens.accessToken()))
                .exchange();
    }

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

    /** A shift the worker is confirmed for and that started an hour ago. */
    UUID startedShift(TokenPair worker) {
        var shiftId = publish("Kommissionierung", IN_THREE_DAYS, 1);
        claim(shiftId, worker);
        post("/api/v1/shifts/" + shiftId + "/assignments/" + assignmentId(shiftId, workerId(worker)) + "/approve",
                dispatcher).expectStatus().isOk();
        var anHourAgo = Timestamp.from(Instant.now().minus(Duration.ofHours(1)));
        jdbc.sql("update shift set starts_at = ? where id = ?").params(anHourAgo, shiftId).update();
        jdbc.sql("update assignment set starts_at = ? where shift_id = ?").params(anHourAgo, shiftId).update();
        return shiftId;
    }

    void approveHours(UUID shiftId, UUID workerId) {
        var start = Instant.now().minus(Duration.ofHours(1)).truncatedTo(ChronoUnit.SECONDS);
        client.put().uri("/api/v1/shifts/" + shiftId + "/assignments/" + assignmentId(shiftId, workerId) + "/hours")
                .headers(headers -> headers.setBearerAuth(dispatcher.accessToken()))
                .body(Map.of("startedAt", start.toString(), "endedAt", start.plus(Duration.ofHours(1)).toString(),
                        "breakMinutes", 0))
                .exchange().expectStatus().isOk();
    }

    UUID assignmentId(UUID shiftId, UUID workerId) {
        return jdbc.sql("select id from assignment where shift_id = ? and worker_id = ?")
                .params(shiftId, workerId).query(UUID.class).single();
    }

    UUID accountId(UUID workerId) {
        return jdbc.sql("select user_account_id from worker where id = ?").param(workerId).query(UUID.class).single();
    }

    int count(String table, String column, UUID id) {
        return jdbc.sql("select count(*) from " + table + " where " + column + " = ?").param(id)
                .query(Integer.class).single();
    }

    /** The tables of the application that hold the text in any column. */
    List<String> rowsContaining(String text) {
        return jdbc.sql("select table_name from information_schema.tables"
                        + " where table_schema = 'public' and table_type = 'BASE TABLE'")
                .query(String.class).list().stream()
                .filter(table -> jdbc.sql("select count(*) from \"" + table + "\" t where strpos(t::text, ?) > 0")
                        .param(text).query(Integer.class).single() > 0)
                .toList();
    }
}
