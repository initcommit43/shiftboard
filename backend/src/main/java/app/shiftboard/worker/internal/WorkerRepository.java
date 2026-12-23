package app.shiftboard.worker.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface WorkerRepository extends Repository<Worker, UUID> {

    Worker save(Worker worker);

    Worker saveAndFlush(Worker worker);

    Optional<Worker> findByUserAccountId(UUID userAccountId);

    /** Deleted workers included. */
    List<Worker> findAllById(Iterable<UUID> ids);

    @Query("select w.id from Worker w where w.status = :status and w.notificationsPaused = false")
    List<UUID> findIdsByStatusAndNotificationsPausedFalse(WorkerStatus status);

    Page<Worker> findByDeletedAtIsNull(Pageable pageable);

    Page<Worker> findByStatusAndDeletedAtIsNull(WorkerStatus status, Pageable pageable);

    /** Locks the row, so that two concurrent decisions on the same signup run one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Worker w where w.id = :id and w.deletedAt is null")
    Optional<Worker> findByIdForUpdate(UUID id);

    /** Like {@link #findByIdForUpdate}, by the worker's account. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Worker w where w.userAccountId = :userAccountId")
    Optional<Worker> findByUserAccountIdForUpdate(UUID userAccountId);

    /** The worker, unless deleted, with a shared lock that keeps them from being deleted. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select w from Worker w where w.id = :id and w.deletedAt is null")
    Optional<Worker> findByIdForShare(UUID id);
}
