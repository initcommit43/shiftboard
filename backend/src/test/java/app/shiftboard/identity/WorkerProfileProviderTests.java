package app.shiftboard.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.Optional;
import java.util.UUID;

import app.shiftboard.system.ApiException;
import org.junit.jupiter.api.Test;

class WorkerProfileProviderTests {

    private static final UUID ACCOUNT = UUID.randomUUID();

    private static final UUID WORKER = UUID.randomUUID();

    @Test
    void anApprovedWorkerIsActive() {
        assertThat(provider("ACTIVE").activeWorker(ACCOUNT)).isEqualTo(WORKER);
    }

    @Test
    void aWorkerTheAgencyHasNotApprovedIsNot() {
        assertNotActive(provider("PENDING"));
        assertNotActive(provider("INACTIVE"));
    }

    @Test
    void anAccountThatIsNoWorkerIsNot() {
        assertNotActive(_ -> Optional.empty());
    }

    private static WorkerProfileProvider provider(String status) {
        return accountId -> accountId.equals(ACCOUNT)
                ? Optional.of(new WorkerProfile(WORKER, "Alex", "Morgan", status))
                : Optional.empty();
    }

    private static void assertNotActive(WorkerProfileProvider provider) {
        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> provider.activeWorker(ACCOUNT))
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("worker_not_active"));
    }
}
