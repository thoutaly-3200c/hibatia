package com.collegeconnect.discussion.service;

import com.collegeconnect.discussion.dto.WsPayloads;
import com.collegeconnect.discussion.entity.ChatMessage;
import com.collegeconnect.discussion.repository.ChatMessageRepository;
import com.collegeconnect.discussion.repository.ChatroomMemberRepository;
import com.collegeconnect.discussion.repository.ChatroomRepository;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatMessageService {

    private final ChatMessageRepository    messageRepo;
    private final ChatroomRepository       chatroomRepo;
    private final ChatroomMemberRepository memberRepo;
    private final UserRepository           userRepo;
    private final RedisPubSubService       pubSub;

    @Value("${discussion.message.max-content-length:4000}")
    private int maxContentLength;

    // ── Send message ──────────────────────────────────────────────────────────
    public ChatMessage send(WsPayloads.SendMessagePayload payload, UUID senderId) {
        // Membership check
        if (!memberRepo.existsByChatroomIdAndUserId(payload.getChatroomId(), senderId))
            throw new ForbiddenException("You are not a member of this chatroom");

        User sender = findUser(senderId);

        // Content validation
        if (payload.getContent() != null && payload.getContent().length() > maxContentLength)
            throw new BadRequestException("Message exceeds maximum length of " + maxContentLength);

        // Resolve reply preview
        String replyPreview = null;
        if (payload.getReplyToId() != null) {
            replyPreview = messageRepo.findById(payload.getReplyToId())
                    .map(m -> truncate(m.getContent(), 100))
                    .orElse(null);
        }

        // Persist to MongoDB
        ChatMessage message = ChatMessage.builder()
                .chatroomId(payload.getChatroomId())
                .senderId(senderId)
                .senderUsername(sender.getUsername())
                .senderAvatar(sender.getAvatarUrl())
                .messageType(payload.getMessageType() != null
                        ? payload.getMessageType() : ChatMessage.MessageType.TEXT)
                .content(payload.getContent())
                .mediaUrl(payload.getMediaUrl())
                .mediaType(payload.getMediaType())
                .fileName(payload.getFileName())
                .fileSizeBytes(payload.getFileSizeBytes())
                .replyToId(payload.getReplyToId())
                .replyPreview(replyPreview)
                .mentionedUserIds(payload.getMentionedUserIds())
                .sentAt(Instant.now())
                .build();

        messageRepo.save(message);

        // Update chatroom last-message preview (async-friendly)
        chatroomRepo.updateLastMessage(payload.getChatroomId(),
                truncate(payload.getContent() != null ? payload.getContent() : "📎 Attachment", 200));

        // Build and publish the WS event via Redis so all nodes receive it
        WsPayloads.MessageEvent event = toMessageEvent(message, "NEW");
        pubSub.publishChatMessage(payload.getChatroomId(), event);

        // Push @mention notifications to mentioned users
        if (payload.getMentionedUserIds() != null) {
            payload.getMentionedUserIds().forEach(uid ->
                    log.debug("Mention notification queued for user {}", uid));
            // Full notification dispatch is handled by NotificationService
            // (called from the WebSocket controller after this returns)
        }

        return message;
    }

    // ── Edit message ──────────────────────────────────────────────────────────
    public ChatMessage edit(String messageId, UUID userId, String newContent) {
        ChatMessage msg = findMessage(messageId);
        if (!msg.getSenderId().equals(userId))
            throw new ForbiddenException("You can only edit your own messages");
        if (newContent == null || newContent.isBlank())
            throw new BadRequestException("Edited content cannot be empty");

        msg.setContent(newContent);
        msg.setIsEdited(true);
        msg.setEditedAt(Instant.now());
        messageRepo.save(msg);

        pubSub.publishChatMessage(msg.getChatroomId(), toMessageEvent(msg, "EDIT"));
        return msg;
    }

    // ── Delete message ────────────────────────────────────────────────────────
    public void delete(String messageId, UUID userId) {
        ChatMessage msg = findMessage(messageId);
        // Allow sender or chatroom admin/mod to delete
        if (!msg.getSenderId().equals(userId)) {
            if (!memberRepo.existsByChatroomIdAndUserIdAndRole(
                    msg.getChatroomId(), userId, com.collegeconnect.discussion.entity.ChatroomMember.MemberRole.ADMIN)
                && !memberRepo.existsByChatroomIdAndUserIdAndRole(
                    msg.getChatroomId(), userId, com.collegeconnect.discussion.entity.ChatroomMember.MemberRole.MODERATOR))
                throw new ForbiddenException("You cannot delete this message");
        }

        msg.setIsDeleted(true);
        msg.setDeletedAt(Instant.now());
        msg.setContent("[deleted]");
        messageRepo.save(msg);

        pubSub.publishChatMessage(msg.getChatroomId(), toMessageEvent(msg, "DELETE"));
    }

    // ── React to message ──────────────────────────────────────────────────────
    public ChatMessage react(String messageId, UUID userId, String emoji) {
        ChatMessage msg = findMessage(messageId);
        User user = findUser(userId);

        List<ChatMessage.MessageReaction> reactions =
                msg.getReactions() != null ? new ArrayList<>(msg.getReactions()) : new ArrayList<>();

        // Find existing reaction for this emoji
        Optional<ChatMessage.MessageReaction> existing = reactions.stream()
                .filter(r -> r.getEmoji().equals(emoji))
                .findFirst();

        if (existing.isPresent()) {
            ChatMessage.MessageReaction reaction = existing.get();
            List<UUID> userIds = new ArrayList<>(reaction.getUserIds());
            if (userIds.contains(userId)) {
                // Toggle off
                userIds.remove(userId);
                if (userIds.isEmpty()) {
                    reactions.remove(reaction);
                } else {
                    reaction.setUserIds(userIds);
                    reaction.setCount(userIds.size());
                }
            } else {
                // Add user to existing emoji
                userIds.add(userId);
                reaction.setUserIds(userIds);
                reaction.setCount(userIds.size());
            }
        } else {
            // New emoji reaction
            reactions.add(ChatMessage.MessageReaction.builder()
                    .emoji(emoji)
                    .count(1)
                    .userIds(List.of(userId))
                    .build());
        }

        msg.setReactions(reactions);
        messageRepo.save(msg);

        pubSub.publishChatMessage(msg.getChatroomId(), toMessageEvent(msg, "REACT"));
        return msg;
    }

    // ── Message history ───────────────────────────────────────────────────────

    /**
     * Initial load: most recent N messages (newest first).
     */
    public List<ChatMessage> getHistory(UUID chatroomId, UUID userId, int limit) {
        if (!memberRepo.existsByChatroomIdAndUserId(chatroomId, userId))
            throw new ForbiddenException("Not a member of this chatroom");
        return messageRepo.findByChatroomIdAndIsDeletedFalseOrderBySentAtDesc(
                chatroomId, PageRequest.of(0, Math.min(limit, 100)));
    }

    /**
     * Cursor-based pagination: load messages before a given timestamp.
     */
    public List<ChatMessage> getHistoryBefore(UUID chatroomId, UUID userId,
                                               Instant before, int limit) {
        if (!memberRepo.existsByChatroomIdAndUserId(chatroomId, userId))
            throw new ForbiddenException("Not a member of this chatroom");
        return messageRepo.findByChatroomIdAndSentAtBeforeAndIsDeletedFalse(
                chatroomId, before,
                PageRequest.of(0, Math.min(limit, 100),
                        Sort.by(Sort.Direction.DESC, "sentAt")));
    }

    /**
     * Unread count since the user's last read timestamp.
     */
    public long getUnreadCount(UUID chatroomId, UUID userId) {
        return memberRepo.findByChatroomIdAndUserId(chatroomId, userId)
                .map(m -> m.getLastReadAt() != null
                        ? messageRepo.countByChatroomIdAndSentAtAfterAndSenderIdNot(
                                chatroomId, m.getLastReadAt(), userId)
                        : 0L)
                .orElse(0L);
    }

    // ── Search within a room ──────────────────────────────────────────────────
    public List<ChatMessage> search(UUID chatroomId, UUID userId, String query, int page, int size) {
        if (!memberRepo.existsByChatroomIdAndUserId(chatroomId, userId))
            throw new ForbiddenException("Not a member of this chatroom");
        return messageRepo.searchInRoom(chatroomId, query,
                PageRequest.of(page, size)).getContent();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private ChatMessage findMessage(String id) {
        return messageRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found"));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private WsPayloads.MessageEvent toMessageEvent(ChatMessage msg, String action) {
        return WsPayloads.MessageEvent.builder()
                .id(msg.getId())
                .chatroomId(msg.getChatroomId())
                .senderId(msg.getSenderId())
                .senderUsername(msg.getSenderUsername())
                .senderAvatar(msg.getSenderAvatar())
                .messageType(msg.getMessageType())
                .content(msg.getContent())
                .mediaUrl(msg.getMediaUrl())
                .mediaType(msg.getMediaType())
                .fileName(msg.getFileName())
                .fileSizeBytes(msg.getFileSizeBytes())
                .replyToId(msg.getReplyToId())
                .replyPreview(msg.getReplyPreview())
                .reactions(msg.getReactions())
                .mentionedUserIds(msg.getMentionedUserIds())
                .isEdited(Boolean.TRUE.equals(msg.getIsEdited()))
                .isDeleted(Boolean.TRUE.equals(msg.getIsDeleted()))
                .sentAt(msg.getSentAt())
                .eventAction(action)
                .build();
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
