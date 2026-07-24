package com.collegeconnect.discussion.dto;

import com.collegeconnect.discussion.entity.Chatroom;
import com.collegeconnect.discussion.entity.LiveSession;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

// ── REST Request DTOs ─────────────────────────────────────────────────────────

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class CreateChatroomRequest {
    @NotBlank @Size(min = 2, max = 150) private String name;
    @Size(max = 500)                    private String description;
    private UUID                        communityId;
    private Chatroom.ChatContext        contextType;
    private UUID                        contextId;
    @Builder.Default
    private Chatroom.RoomType           roomType = Chatroom.RoomType.GROUP;
}

@Data @NoArgsConstructor @AllArgsConstructor @Builder
class UpdateChatroomRequest {
    @Size(min = 2, max = 150) private String name;
    @Size(max = 500)          private String description;
}

@Data @NoArgsConstructor @AllArgsConstructor @Builder
class CreateLiveSessionRequest {
    @NotBlank @Size(min = 2, max = 200) private String title;
    @Size(max = 2000)                   private String description;
    private String                      thumbnailUrl;
    private UUID                        communityId;
    private Chatroom.ChatContext        contextType;
    private UUID                        contextId;
    @NotNull
    private LiveSession.SessionType     sessionType;
    private Instant                     scheduledAt;
    private Integer                     maxViewers;
    @Builder.Default
    private boolean                     isPublic = true;
    @Builder.Default
    private boolean                     handRaiseEnabled = true;
}

// ── REST Response DTOs ────────────────────────────────────────────────────────

@Data @NoArgsConstructor @AllArgsConstructor @Builder
class ChatroomResponse {
    private UUID                  id;
    private String                name;
    private String                description;
    private UUID                  communityId;
    private Chatroom.ChatContext  contextType;
    private UUID                  contextId;
    private Chatroom.RoomType     roomType;
    private String                createdByUsername;
    private String                lastMessagePreview;
    private Instant               lastMessageAt;
    private long                  memberCount;
    private long                  unreadCount;
    private boolean               isArchived;
    private Instant               createdAt;
}

@Data @NoArgsConstructor @AllArgsConstructor @Builder
class LiveSessionResponse {
    private UUID                      id;
    private String                    title;
    private String                    description;
    private String                    thumbnailUrl;
    private UUID                      communityId;
    private String                    hostUsername;
    private String                    hostAvatar;
    private LiveSession.SessionType   sessionType;
    private LiveSession.SessionStatus status;
    private String                    joinUrl;
    private String                    recordingUrl;
    private UUID                      chatroomId;
    private Instant                   scheduledAt;
    private Instant                   startedAt;
    private Instant                   endedAt;
    private int                       currentViewers;
    private int                       peakViewers;
    private boolean                   handRaiseEnabled;
    private boolean                   isPublic;
    private Instant                   createdAt;
}

@Data @NoArgsConstructor @AllArgsConstructor @Builder
class MessagePageResponse {
    private java.util.List<com.collegeconnect.discussion.entity.ChatMessage> messages;
    private String  nextCursor;    // ISO timestamp for next page
    private boolean hasMore;
}
