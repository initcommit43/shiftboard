package app.shiftboard.identity;

import java.util.UUID;

/**
 * @param status {@code PENDING}, {@code ACTIVE} or {@code INACTIVE}
 */
public record WorkerProfile(UUID id, String firstName, String lastName, String status) {

    /** Whether the agency has approved the worker: only then do they see shifts, messages and the like. */
    public boolean active() {
        return "ACTIVE".equals(status);
    }
}
