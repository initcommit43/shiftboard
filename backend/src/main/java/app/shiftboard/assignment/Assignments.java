package app.shiftboard.assignment;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The claims of the current agency, as other modules need them.
 */
public interface Assignments {

    /** The workers whose claim on the shift is confirmed. */
    List<UUID> confirmedWorkers(UUID shiftId);

    /** The workers who hold a confirmed spot, or held one until the shift was over. */
    List<UUID> bookedWorkers(UUID shiftId);

    /** How many {@link #bookedWorkers} each shift has; shifts without any are left out. */
    Map<UUID, Integer> bookedCounts(Collection<UUID> shiftIds);
}
