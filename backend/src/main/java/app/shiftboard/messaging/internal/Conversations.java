package app.shiftboard.messaging.internal;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;

import app.shiftboard.agency.TenantContext;
import app.shiftboard.messaging.MessageSent;
import app.shiftboard.shift.ShiftChanged;
import app.shiftboard.shift.Shifts;
import app.shiftboard.worker.Workers;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes into the conversation of a worker, which the first message creates. Every write moves
 * the conversation up in the inbox and tells the open streams once it is committed; a message
 * from a person is also announced as {@link MessageSent}, for push.
 */
@Component
class Conversations {

    private final ConversationRepository conversations;

    private final MessageRepository messages;

    private final Shifts shifts;

    private final ConversationStreams streams;

    private final ApplicationEventPublisher events;

    private final Workers workers;

    Conversations(
            ConversationRepository conversations, MessageRepository messages, Shifts shifts,
            ConversationStreams streams, ApplicationEventPublisher events, Workers workers) {
        this.conversations = conversations;
        this.messages = messages;
        this.shifts = shifts;
        this.streams = streams;
        this.events = events;
        this.workers = workers;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    Message fromWorker(UUID workerId, String body, UUID shiftId) {
        var message = post(workerId, (conversationId, now) -> Message.fromWorker(conversationId, body, shiftId, now));
        events.publishEvent(new MessageSent(
                TenantContext.require(), message.getId(), workerId, true, false, shiftId));
        return message;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    Message fromAgency(UUID workerId, UUID senderUserId, String body, UUID shiftId) {
        var message = post(workerId, (conversationId, now) ->
                Message.fromAgency(conversationId, senderUserId, body, shiftId, now));
        events.publishEvent(new MessageSent(
                TenantContext.require(), message.getId(), workerId, false, false, shiftId));
        return message;
    }

    /** One worker's copy of a message to everyone confirmed for a shift. */
    @Transactional(propagation = Propagation.MANDATORY)
    Message broadcast(UUID workerId, UUID senderUserId, String body, UUID shiftId) {
        var message = post(workerId, (conversationId, now) ->
                Message.broadcast(conversationId, senderUserId, body, shiftId, now));
        events.publishEvent(new MessageSent(
                TenantContext.require(), message.getId(), workerId, false, true, shiftId));
        return message;
    }

    /**
     * Tells the worker what happened to their claim on the shift, once per {@code dedupKey}. Runs
     * in a transaction of its own, after the change it reports was committed. A worker who deleted
     * their account in the meantime is left out.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void system(UUID workerId, UUID shiftId, SystemEvent event, String dedupKey) {
        if (!workers.existsAndLock(workerId) || messages.existsByDedupKey(dedupKey)) {
            return;
        }
        var text = SystemMessageTexts.of(event, shifts.find(shiftId).orElseThrow());
        post(workerId, (conversationId, now) -> Message.system(conversationId, event, text, shiftId, dedupKey, now));
    }

    /** Tells the worker what changed on the shift, with the new values (ADR 0026); like {@link #system}. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void shiftChanged(UUID workerId, UUID shiftId, Set<ShiftChanged.Change> changes, String dedupKey) {
        if (!workers.existsAndLock(workerId) || messages.existsByDedupKey(dedupKey)) {
            return;
        }
        var text = SystemMessageTexts.change(changes, shifts.find(shiftId).orElseThrow());
        post(workerId, (conversationId, now) ->
                Message.system(conversationId, SystemEvent.SHIFT_CHANGED, text, shiftId, dedupKey, now));
    }

    /** Marks the other side's messages as read and tells the open streams, if any were unread. */
    @Transactional(propagation = Propagation.MANDATORY)
    void markRead(Conversation conversation, boolean fromWorker) {
        if (messages.markRead(conversation.getId(), fromWorker, Instant.now()) > 0) {
            notice(conversation, ConversationStreams.Change.READ);
        }
    }

    /** Deletes the worker's conversation with every message in it, if there is one. */
    @Transactional(propagation = Propagation.MANDATORY)
    void delete(UUID workerId) {
        conversations.findByWorkerId(workerId).ifPresent(conversation -> {
            messages.deleteByConversationId(conversation.getId());
            conversations.delete(conversation);
            notice(conversation, ConversationStreams.Change.MESSAGE);
        });
    }

    private Message post(UUID workerId, BiFunction<UUID, Instant, Message> build) {
        var now = Instant.now();
        conversations.createIfMissing(TenantContext.require(), workerId, now);
        var conversation = conversations.findByWorkerId(workerId).orElseThrow();
        conversation.messageAt(now);
        var message = messages.saveAndFlush(build.apply(conversation.getId(), now));
        notice(conversation, ConversationStreams.Change.MESSAGE);
        return message;
    }

    private void notice(Conversation conversation, ConversationStreams.Change change) {
        streams.changed(conversation.getAgencyId(), conversation.getWorkerId(), conversation.getId(), change);
    }
}
