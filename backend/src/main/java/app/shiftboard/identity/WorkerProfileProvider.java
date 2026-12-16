package app.shiftboard.identity;

import java.util.Optional;
import java.util.UUID;

import app.shiftboard.system.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Supplies the worker profile shown with the current user. Implemented by the worker module,
 * so that this module does not depend on it.
 */
public interface WorkerProfileProvider {

    Optional<WorkerProfile> findByAccountId(UUID accountId);

    /**
     * The worker id of the account, for what only workers the agency has approved may do.
     *
     * @throws ApiException {@code worker_not_active} for a worker the agency has not approved, or
     *         an account that is no worker
     */
    default UUID activeWorker(UUID accountId) {
        return findByAccountId(accountId)
                .filter(WorkerProfile::active)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.FORBIDDEN, "worker_not_active",
                        "Only workers the agency has approved can do this."))
                .id();
    }
}
