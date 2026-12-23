package app.shiftboard.messaging;

import java.util.Optional;
import java.util.UUID;

/**
 * The messages of the current agency, as other modules need them.
 */
public interface Messages {

    /** The text of a message; empty if it no longer exists. */
    Optional<String> text(UUID messageId);
}
