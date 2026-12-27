package app.shiftboard.worker.internal;

import java.time.Instant;
import java.util.UUID;

import app.shiftboard.agency.TenantContext;
import app.shiftboard.identity.UserAccounts;
import app.shiftboard.system.ApiException;
import app.shiftboard.worker.OpenHours;
import app.shiftboard.worker.WorkerDeleted;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deletes a worker's account: the login goes, the worker is anonymized, and the other modules
 * remove what they keep in the same transaction (ADR 0017, ADR 0036).
 */
@Service
class WorkerDeletionService {

    private final WorkerRepository workers;
    private final UserAccounts userAccounts;
    private final OpenHours openHours;
    private final ApplicationEventPublisher events;

    WorkerDeletionService(
            WorkerRepository workers, UserAccounts userAccounts, OpenHours openHours,
            ApplicationEventPublisher events) {
        this.workers = workers;
        this.userAccounts = userAccounts;
        this.openHours = openHours;
        this.events = events;
    }

    /** The worker deletes their own account and confirms it with their password. */
    @Transactional
    void deleteOwn(UUID accountId, String password) {
        userAccounts.confirmPassword(accountId, password);
        delete(workers.findByUserAccountIdForUpdate(accountId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "worker_not_found", "The account is already deleted.")));
    }

    /** A dispatcher deletes the account of a worker who asked for it. */
    @Transactional
    void deleteOnRequest(UUID workerId) {
        var worker = workers.findByIdForUpdate(workerId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "worker_not_found", "The agency has no worker with this id."));
        worker.requireDecided();
        delete(worker);
    }

    private void delete(Worker worker) {
        if (openHours.existFor(worker.getId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "hours_not_approved",
                    "The agency has not approved all hours of this worker yet.");
        }
        var accountId = worker.getUserAccountId();
        worker.anonymize(Instant.now());
        // Written first, because the worker refers to the account.
        workers.saveAndFlush(worker);
        userAccounts.delete(accountId);
        events.publishEvent(new WorkerDeleted(TenantContext.require(), worker.getId()));
    }
}
