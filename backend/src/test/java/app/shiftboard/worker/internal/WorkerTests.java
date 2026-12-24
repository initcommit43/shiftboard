package app.shiftboard.worker.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import app.shiftboard.system.ApiException;
import org.junit.jupiter.api.Test;

class WorkerTests {

    @Test
    void signsUpAsPendingWithoutQualifications() {
        var worker = new Worker(UUID.randomUUID(), "Lena", "Hofer", LocalDate.of(1996, 3, 14), "+43 660 5550101");

        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.PENDING);
        assertThat(worker.getQualificationIds()).isEmpty();
    }

    @Test
    void approvingAPendingWorkerActivatesIt() {
        var worker = pendingWorker();

        worker.approve();

        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.ACTIVE);
    }

    @Test
    void rejectingAPendingWorkerDeactivatesIt() {
        var worker = pendingWorker();

        worker.reject();

        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.INACTIVE);
    }

    @Test
    void anonymizingRemovesEverythingPersonal() {
        var worker = pendingWorker();
        worker.approve();
        worker.getQualificationIds().add(UUID.randomUUID());

        worker.anonymize(Instant.now());

        assertThat(worker.getFirstName() + " " + worker.getLastName()).isEqualTo("Gelöschte:r Mitarbeiter:in");
        assertThat(worker.getUserAccountId()).isNull();
        assertThat(worker.getDateOfBirth()).isNull();
        assertThat(worker.getPhone()).isNull();
        assertThat(worker.getQualificationIds()).isEmpty();
        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.INACTIVE);
        assertThat(worker.getDeletedAt()).isNotNull();
    }

    @Test
    void anApprovedWorkerCannotBeDecidedAgain() {
        var worker = pendingWorker();
        worker.approve();

        assertThatExceptionOfType(WorkerNotPendingException.class).isThrownBy(worker::approve);
        assertThatExceptionOfType(WorkerNotPendingException.class).isThrownBy(worker::reject);
        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.ACTIVE);
    }

    @Test
    void aRejectedWorkerCannotBeDecidedAgain() {
        var worker = pendingWorker();
        worker.reject();

        assertThatExceptionOfType(WorkerNotPendingException.class).isThrownBy(worker::approve);
        assertThatExceptionOfType(WorkerNotPendingException.class).isThrownBy(worker::reject);
        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.INACTIVE);
    }

    @Test
    void anActiveWorkerLeavesThePoolOnceAndComesBack() {
        var worker = pendingWorker();
        worker.approve();

        assertThat(worker.deactivate()).isTrue();
        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.INACTIVE);
        assertThat(worker.deactivate()).as("already inactive").isFalse();

        worker.reactivate();
        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.ACTIVE);
    }

    @Test
    void aRejectedWorkerCanBeTakenIntoThePoolLater() {
        var worker = pendingWorker();
        worker.reject();

        worker.reactivate();

        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.ACTIVE);
    }

    @Test
    void aPendingSignupIsDecidedInsteadOfDeactivated() {
        var worker = pendingWorker();

        assertThatExceptionOfType(ApiException.class).isThrownBy(worker::deactivate)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("worker_pending"));
        assertThatExceptionOfType(ApiException.class).isThrownBy(worker::reactivate)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("worker_pending"));
        assertThat(worker.getStatus()).isEqualTo(WorkerStatus.PENDING);
    }

    @Test
    void onlyAPendingSignupIsUndecided() {
        var worker = pendingWorker();

        assertThatExceptionOfType(ApiException.class).isThrownBy(worker::requireDecided)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("worker_pending"));

        worker.reject();
        worker.requireDecided();
        worker.reactivate();
        worker.requireDecided();
    }

    private static Worker pendingWorker() {
        return new Worker(UUID.randomUUID(), "Jakob", "Steiner", LocalDate.of(1988, 11, 2), "+43 660 5550102");
    }
}
