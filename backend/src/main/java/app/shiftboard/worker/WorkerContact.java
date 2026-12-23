package app.shiftboard.worker;

import java.util.UUID;

/**
 * How the agency reaches a worker.
 *
 * @param phone null once the worker is deleted
 */
public record WorkerContact(UUID id, String firstName, String lastName, String phone) {
}
