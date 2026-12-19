package app.shiftboard.worker;

import java.util.UUID;

/**
 * The agency took an active worker out of its pool; the worker is inactive.
 */
public record WorkerDeactivated(UUID agencyId, UUID workerId) {
}
