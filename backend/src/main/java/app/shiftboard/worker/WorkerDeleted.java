package app.shiftboard.worker;

import java.util.UUID;

/**
 * A worker's account was deleted. Published inside the deleting transaction, so that every module
 * removes what it keeps about the worker together with the account.
 */
public record WorkerDeleted(UUID agencyId, UUID workerId) {
}
