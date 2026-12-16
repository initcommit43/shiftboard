package app.shiftboard.assignment.internal;

/** Why an assignment was cancelled. */
enum CancelCause {
    /** The worker dropped out. */
    WORKER,
    /** The agency took the worker off the shift. */
    REMOVED,
    /** The agency called off the whole shift. */
    SHIFT_CANCELLED
}
