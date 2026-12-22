package app.shiftboard.notification.internal;

import app.shiftboard.worker.WorkerDeleted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Forgets the devices of a deleted worker, inside the transaction that deletes them. */
@Component
class PushTokenCleanup {

    private final PushService push;

    PushTokenCleanup(PushService push) {
        this.push = push;
    }

    @EventListener
    void on(WorkerDeleted deleted) {
        push.forget(deleted.workerId());
    }
}
