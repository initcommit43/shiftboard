package app.shiftboard.worker.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import app.shiftboard.system.ApiException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.TenantId;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.http.HttpStatus;

/**
 * A person in an agency's pool. Signs up as pending; the agency then approves or rejects.
 */
@Entity
@Table(name = "worker")
class Worker {

    // Shown to the agency and the client in place of the name, wherever past shifts list the worker.
    static final String DELETED_FIRST_NAME = "Gelöschte:r";

    static final String DELETED_LAST_NAME = "Mitarbeiter:in";

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @TenantId
    private UUID agencyId;

    private UUID userAccountId;

    private String firstName;

    private String lastName;

    private LocalDate dateOfBirth;

    private String phone;

    @Enumerated(EnumType.STRING)
    private WorkerStatus status;

    // Loaded for a whole page of workers at once instead of one query per worker.
    @ElementCollection
    @CollectionTable(name = "worker_qualification", joinColumns = @JoinColumn(name = "worker_id"))
    @Column(name = "qualification_id")
    @BatchSize(size = 100)
    private Set<UUID> qualificationIds = new HashSet<>();

    @CreationTimestamp
    private Instant createdAt;

    /** No push for new shifts while true; decisions and messages still reach the worker. */
    private boolean notificationsPaused;

    @UpdateTimestamp
    private Instant updatedAt;

    /** When the account was deleted; from then on, nothing personal is left here. */
    private Instant deletedAt;

    protected Worker() {
    }

    Worker(UUID userAccountId, String firstName, String lastName, LocalDate dateOfBirth, String phone) {
        this.userAccountId = userAccountId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.status = WorkerStatus.PENDING;
    }

    void approve() {
        decide(WorkerStatus.ACTIVE);
    }

    void reject() {
        decide(WorkerStatus.INACTIVE);
    }

    /**
     * Takes the worker out of the pool.
     *
     * @return whether that changed anything; an inactive worker stays as they are
     */
    boolean deactivate() {
        return change(WorkerStatus.INACTIVE);
    }

    /** Takes a deactivated or rejected worker back into the pool. */
    void reactivate() {
        change(WorkerStatus.ACTIVE);
    }

    /**
     * Removes everything personal for good; what remains only keeps past shifts complete
     * (ADR 0017). Every new personal field has to be cleared here.
     */
    void anonymize(Instant now) {
        if (deletedAt != null) {
            throw new IllegalStateException("Worker " + id + " is already deleted");
        }
        deletedAt = now;
        status = WorkerStatus.INACTIVE;
        userAccountId = null;
        firstName = DELETED_FIRST_NAME;
        lastName = DELETED_LAST_NAME;
        dateOfBirth = null;
        phone = null;
        notificationsPaused = false;
        qualificationIds.clear();
    }

    /** The agency changes or deletes a worker only once it has decided on their signup. */
    void requireDecided() {
        if (status == WorkerStatus.PENDING) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "worker_pending", "The signup of this worker has not been decided yet.");
        }
    }

    private boolean change(WorkerStatus target) {
        requireDecided();
        var changed = status != target;
        status = target;
        return changed;
    }

    private void decide(WorkerStatus decision) {
        if (status != WorkerStatus.PENDING) {
            throw new WorkerNotPendingException();
        }
        status = decision;
    }

    void pauseNewShiftNotifications(boolean paused) {
        notificationsPaused = paused;
    }

    boolean isNotificationsPaused() {
        return notificationsPaused;
    }

    UUID getId() {
        return id;
    }

    UUID getUserAccountId() {
        return userAccountId;
    }

    String getFirstName() {
        return firstName;
    }

    String getLastName() {
        return lastName;
    }

    LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    String getPhone() {
        return phone;
    }

    WorkerStatus getStatus() {
        return status;
    }

    Set<UUID> getQualificationIds() {
        return qualificationIds;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getDeletedAt() {
        return deletedAt;
    }
}
