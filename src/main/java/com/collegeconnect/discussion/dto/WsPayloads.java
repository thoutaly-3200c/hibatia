package com.collegeconnect.discussion.dto;

import com.collegeconnect.discussion.entity.ChatMessage;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * All WebSocket payload DTOs live here.
 *
 * Client → Server  (SEND to /app/chat.*)
 * Server → Client  (SUBSCRIBE to /topic/chat.*)
 */
public final class WsPayloads {

    private WsPayloads() {}

    // ─────────────────────────────────────────────────────────────────────────
    //  INBOUND  (client → server)
    // ─────────────────────────────────────────────────────────────────────────

    /** Client sends this to send a message */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SendMessagePayload {
        private UUID   chatroomId;
        private String content;
        private ChatMessage.MessageType messageType;   // default TEXT
        private String mediaUrl;
        private String mediaType;
        private String fileName;
        private Long   fileSizeBytes;
        private String replyToId;                      // null if not a reply
        private List<UUID> mentionedUserIds;
    }

    /** Client sends this to edit a message */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class EditMessagePayload {
        private String messageId;
        private String newContent;
    }

    /** Client sends this to delete a message */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DeleteMessagePayload {
        private String messageId;
    }

    /** Client sends this to react to a message */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ReactPayload {
        private String messageId;
        private String emoji;                          // e.g. "👍"
    }

    /** Client sends this to signal typing */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TypingPayload {
        private UUID   chatroomId;
        private boolean isTyping;
    }

    /** Client sends this when they read up to a certain message */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ReadReceiptPayload {
        private UUID    chatroomId;
        private Instant readAt;
    }

    // Live-session specific
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class HandRaisePayload {
        private UUID    sessionId;
        private boolean raised;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  OUTBOUND  (server → client)
    // ─────────────────────────────────────────────────────────────────────────

    /** Full message pushed to /topic/chat.{chatroomId} */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MessageEvent {
        private String  id;
        private UUID    chatroomId;
        private UUID    senderId;
        private String  senderUsername;
        private String  senderAvatar;
        private ChatMessage.MessageType messageType;
        private String  content;
        private String  mediaUrl;
        private String  mediaType;
        private String  fileName;
        private Long    fileSizeBytes;
        private String  replyToId;
        private String  replyPreview;
        private List<ChatMessage.MessageReaction> reactions;
        private List<UUID> mentionedUserIds;
        private boolean isEdited;
        private boolean isDeleted;
        private Instant sentAt;
        private String  eventAction;   // "NEW" | "EDIT" | "DELETE" | "REACT"
    }

    /** Typing indicator pushed to /topic/chat.{chatroomId}.typing */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TypingEvent {
        private UUID   chatroomId;
        private UUID   userId;
        private String username;
        private boolean isTyping;
    }

    /** Presence event: user joined / left room */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PresenceEvent {
        private UUID    chatroomId;
        private UUID    userId;
        private String  username;
        private String  avatarUrl;
        private String  action;        // "JOINED" | "LEFT" | "ONLINE" | "OFFLINE"
        private Instant timestamp;
    }

    /** Live session viewer count update */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ViewerCountEvent {
        private UUID sessionId;
        private int  currentViewers;
        private int  peakViewers;
    }

    /** Hand-raise queue update for the host */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class HandRaiseEvent {
        private UUID    sessionId;
        private UUID    userId;
        private String  username;
        private boolean raised;
    }

    /** Session status change (LIVE / ENDED / etc.) */
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SessionStatusEvent {
        private UUID   sessionId;
        private String status;
        private Instant timestamp;
    }

    // Debate events
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateEvent {
        private UUID   sessionId;
        private String eventType;   // e.g. STARTED, TEAMS_ANNOUNCED, ROUND_STARTED
        private String message;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateTeamsEvent {
        private UUID sessionId;
        private List<DebateTeamInfo> teams;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateRoundEvent {
        private UUID sessionId;
        private UUID roundId;
        private String roundType;
        private String status;
        private Integer sequence;
        private Integer durationSeconds;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateTurnEvent {
        private UUID sessionId;
        private UUID roundId;
        private UUID turnId;
        private UUID speakerId;
        private String teamCode;
        private String status;
        private Integer orderIndex;
        private Integer extendedSeconds;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateVoteEvent {
        private UUID sessionId;
        private long teamAVotes;
        private long teamBVotes;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateResultEvent {
        private UUID sessionId;
        private String winningTeam;
        private long teamAScore;
        private long teamBScore;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateParticipantEvent {
        private UUID sessionId;
        private UUID userId;
        private String role;
        private String action; // ADDED, REMOVED, DISQUALIFIED
        private String teamCode;
        private Instant timestamp;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DebateTeamInfo {
        private String teamCode;
        private String name;
    }
}
