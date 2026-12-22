package app.shiftboard.messaging.internal;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import app.shiftboard.agency.TenantContext;
import app.shiftboard.assignment.Assignments;
import app.shiftboard.identity.UserAccounts;
import app.shiftboard.identity.WorkerProfileProvider;
import app.shiftboard.messaging.Messages;
import app.shiftboard.messaging.internal.MessagingController.BroadcastResult;
import app.shiftboard.messaging.internal.MessagingController.ConversationPage;
import app.shiftboard.messaging.internal.MessagingController.ConversationResponse;
import app.shiftboard.messaging.internal.MessagingController.ConversationWorker;
import app.shiftboard.messaging.internal.MessagingController.MessagePage;
import app.shiftboard.messaging.internal.MessagingController.MessageResponse;
import app.shiftboard.messaging.internal.MessagingController.MessageShift;
import app.shiftboard.messaging.internal.MessagingController.UnreadCount;
import app.shiftboard.shift.Shifts;
import app.shiftboard.system.ApiException;
import app.shiftboard.system.InvalidFieldException;
import app.shiftboard.worker.Workers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Conversations between the agency and its workers: one per worker, created with its first
 * message.
 */
@Service
class MessagingService implements Messages {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private static final Sort LATEST_CONVERSATION_FIRST = Sort.by(Sort.Direction.DESC, "lastMessageAt", "id");

    private final Conversations conversations;

    private final ConversationRepository conversationRepository;

    private final MessageRepository messages;

    private final WorkerProfileProvider workerProfiles;

    private final Workers workers;

    private final Shifts shifts;

    private final UserAccounts userAccounts;

    private final Assignments assignments;

    private final ConversationStreams streams;

    MessagingService(
            Conversations conversations, ConversationRepository conversationRepository, MessageRepository messages,
            WorkerProfileProvider workerProfiles, Workers workers, Shifts shifts, UserAccounts userAccounts,
            Assignments assignments, ConversationStreams streams) {
        this.conversations = conversations;
        this.conversationRepository = conversationRepository;
        this.messages = messages;
        this.workerProfiles = workerProfiles;
        this.workers = workers;
        this.shifts = shifts;
        this.userAccounts = userAccounts;
        this.assignments = assignments;
        this.streams = streams;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> text(UUID messageId) {
        return messages.findById(messageId).map(Message::getBody);
    }

    // --- the worker's side ----------------------------------------------------------------

    @Transactional(readOnly = true)
    UnreadCount workerUnread(UUID accountId) {
        var unread = conversationRepository.findByWorkerId(workerProfiles.activeWorker(accountId))
                .map(conversation -> messages.countByConversationIdAndFromWorkerFalseAndReadAtIsNull(
                        conversation.getId()))
                .orElse(0L);
        return new UnreadCount(unread);
    }

    /** The newest messages first; what the agency wrote counts as read from now on. */
    @Transactional
    MessagePage workerMessages(UUID accountId, int page, int size) {
        var conversation = conversationRepository.findByWorkerId(workerProfiles.activeWorker(accountId));
        if (conversation.isEmpty()) {
            return new MessagePage(List.of(), page, size, 0, 0);
        }
        conversations.markRead(conversation.get(), false);
        return page(conversation.get().getId(), page, size);
    }

    @Transactional
    MessageResponse workerSend(UUID accountId, String body, UUID shiftId) {
        var workerId = workerProfiles.activeWorker(accountId);
        if (!workers.existsAndLock(workerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "worker_not_active", "The account was just deleted.");
        }
        requireShift(shiftId);
        return responses(List.of(conversations.fromWorker(workerId, body, shiftId))).getFirst();
    }

    @Transactional(readOnly = true)
    SseEmitter workerStream(UUID accountId, Duration lifetime) {
        return streams.openForWorker(workerProfiles.activeWorker(accountId), lifetime);
    }

    // --- the agency's side ----------------------------------------------------------------

    SseEmitter inboxStream(Duration lifetime) {
        return streams.openForStaff(TenantContext.require(), lifetime);
    }

    @Transactional(readOnly = true)
    ConversationPage inbox(int page, int size) {
        var result = conversationRepository.findAll(PageRequest.of(page, size, LATEST_CONVERSATION_FIRST));
        var ids = result.getContent().stream().map(Conversation::getId).toList();
        if (ids.isEmpty()) {
            return new ConversationPage(List.of(), page, size, result.getTotalElements(), result.getTotalPages());
        }
        var latest = messages.findLatest(ids).stream()
                .collect(Collectors.toMap(Message::getConversationId, Function.identity()));
        var latestResponses = responses(List.copyOf(latest.values())).stream()
                .collect(Collectors.toMap(MessageResponse::id, Function.identity()));
        var unread = messages.countUnreadFromWorkers(ids).stream()
                .collect(Collectors.toMap(
                        MessageRepository.UnreadPerConversation::getConversationId,
                        MessageRepository.UnreadPerConversation::getUnread));
        var contacts = workers.contacts(result.getContent().stream().map(Conversation::getWorkerId).toList());
        var content = result.getContent().stream()
                .map(conversation -> {
                    var worker = contacts.get(conversation.getWorkerId());
                    return new ConversationResponse(
                            conversation.getId(),
                            new ConversationWorker(worker.id(), worker.firstName(), worker.lastName()),
                            latestResponses.get(latest.get(conversation.getId()).getId()),
                            unread.getOrDefault(conversation.getId(), 0L));
                })
                .toList();
        return new ConversationPage(content, page, size, result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    UnreadCount inboxUnread() {
        return new UnreadCount(messages.countByFromWorkerTrueAndReadAtIsNull());
    }

    /** The newest messages first; what the worker wrote counts as read by the agency from now on. */
    @Transactional
    MessagePage conversationMessages(UUID conversationId, int page, int size) {
        var conversation = conversation(conversationId);
        conversations.markRead(conversation, true);
        return page(conversation.getId(), page, size);
    }

    @Transactional
    MessageResponse reply(UUID conversationId, UUID accountId, String body, UUID shiftId) {
        var workerId = conversation(conversationId).getWorkerId();
        if (!workers.existsAndLock(workerId)) {
            throw conversationNotFound();
        }
        requireShift(shiftId);
        return responses(List.of(conversations.fromAgency(workerId, accountId, body, shiftId))).getFirst();
    }

    /** Writes the message into the conversation of every confirmed worker of the shift. */
    @Transactional
    BroadcastResult broadcast(UUID shiftId, UUID accountId, String body) {
        if (!shifts.exists(shiftId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "shift_not_found", "The agency has no shift with this id.");
        }
        var recipients = assignments.confirmedWorkers(shiftId).stream().filter(workers::existsAndLock).toList();
        if (recipients.isEmpty()) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "no_recipients", "Nobody is confirmed for this shift yet.");
        }
        for (var workerId : recipients) {
            conversations.broadcast(workerId, accountId, body, shiftId);
        }
        return new BroadcastResult(recipients.size());
    }

    // --- shared ---------------------------------------------------------------------------

    private Conversation conversation(UUID conversationId) {
        return conversationRepository.findById(conversationId)
                .orElseThrow(MessagingService::conversationNotFound);
    }

    private static ApiException conversationNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND, "conversation_not_found", "The agency has no conversation with this id.");
    }

    private MessagePage page(UUID conversationId, int page, int size) {
        Page<Message> result = messages.findByConversationId(conversationId, PageRequest.of(page, size, NEWEST_FIRST));
        return new MessagePage(
                responses(result.getContent()), page, size, result.getTotalElements(), result.getTotalPages());
    }

    private void requireShift(UUID shiftId) {
        if (shiftId != null && shifts.find(shiftId).isEmpty()) {
            throw new InvalidFieldException("shiftId", "not_found");
        }
    }

    // Shifts and sender names come from their modules in one call each, whatever the number of messages.
    private List<MessageResponse> responses(Collection<Message> page) {
        var shiftsById = shifts.findAll(
                page.stream().map(Message::getShiftId).filter(Objects::nonNull).distinct().toList());
        Map<UUID, String> senders = userAccounts.staffContacts(
                        page.stream().map(Message::getSenderUserId).filter(Objects::nonNull).distinct().toList())
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().name()));
        return page.stream()
                .map(message -> {
                    var shift = message.getShiftId() == null ? null : shiftsById.get(message.getShiftId());
                    return new MessageResponse(
                            message.getId(),
                            message.getType(),
                            message.getEvent(),
                            message.getBody(),
                            message.isFromWorker(),
                            message.getSenderUserId() == null ? null : senders.get(message.getSenderUserId()),
                            shift == null ? null : new MessageShift(shift.id(), shift.title(), shift.startsAt()),
                            message.getCreatedAt(),
                            message.getReadAt());
                })
                .toList();
    }
}
