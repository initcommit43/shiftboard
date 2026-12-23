package app.shiftboard.assignment.internal;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import app.shiftboard.assignment.Assignments;
import app.shiftboard.shift.ShiftWaitlists;
import app.shiftboard.worker.OpenHours;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class AssignmentQueries implements Assignments, ShiftWaitlists, OpenHours {

    private final AssignmentRepository assignments;

    AssignmentQueries(AssignmentRepository assignments) {
        this.assignments = assignments;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> confirmedWorkers(UUID shiftId) {
        return assignments.findWorkerIds(shiftId, List.of(AssignmentStatus.CONFIRMED));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> bookedWorkers(UUID shiftId) {
        return assignments.findWorkerIds(shiftId, AssignmentStatus.WORKED);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Integer> bookedCounts(Collection<UUID> shiftIds) {
        return counts(shiftIds, AssignmentStatus.WORKED);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Integer> waitingCounts(Collection<UUID> shiftIds) {
        return counts(shiftIds, AssignmentStatus.WAITLISTED);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existFor(UUID workerId) {
        return assignments.hasWorkedWithoutHours(workerId, AssignmentStatus.WORKED, Instant.now());
    }

    private Map<UUID, Integer> counts(Collection<UUID> shiftIds, AssignmentStatus status) {
        return counts(shiftIds, List.of(status));
    }

    private Map<UUID, Integer> counts(Collection<UUID> shiftIds, Collection<AssignmentStatus> statuses) {
        if (shiftIds.isEmpty()) {
            return Map.of();
        }
        return assignments.countPerShift(shiftIds, statuses).stream()
                .collect(Collectors.toMap(
                        AssignmentRepository.CountPerShift::getShiftId,
                        perShift -> Math.toIntExact(perShift.getCount())));
    }
}
