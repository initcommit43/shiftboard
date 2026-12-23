package app.shiftboard.worker;

import java.util.UUID;

/**
 * Tells whether a worker still waits for the agency to approve hours. Implemented by the
 * assignment module, so that this module does not depend on it.
 */
public interface OpenHours {

    /** Whether the worker has a confirmed spot on a shift that has started, without approved hours. */
    boolean existFor(UUID workerId);
}
