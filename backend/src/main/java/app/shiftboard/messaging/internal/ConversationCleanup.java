package app.shiftboard.messaging.internal;

import app.shiftboard.worker.WorkerDeleted;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Deletes the whole conversation of a deleted worker, inside the transaction that deletes them. */
@Component
class ConversationCleanup {

    private final Conversations conversations;

    ConversationCleanup(Conversations conversations) {
        this.conversations = conversations;
    }

    @EventListener
    void on(WorkerDeleted deleted) {
        conversations.delete(deleted.workerId());
    }
}
