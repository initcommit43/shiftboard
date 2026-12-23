package app.shiftboard.worker;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The workers of the current agency, as other modules need them.
 */
public interface Workers {

    /**
     * Name and phone of the given workers, by worker id; unknown ids are left out. Deleted workers
     * have a placeholder name and no phone.
     */
    Map<UUID, WorkerContact> contacts(Collection<UUID> workerIds);

    /**
     * Whether the worker's account still exists. If so, it cannot be deleted until the current
     * transaction ends: ask this before storing anything personal about a worker.
     */
    boolean existsAndLock(UUID workerId);

    /** The active workers who have not paused notifications about new shifts. */
    List<UUID> reachableForNewShifts();
}
