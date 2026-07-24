package com.collegeconnect.discussion.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Chat message — stored in MongoDB.
 *
 * Optimised for:
 *  - High-write (many messages per second)
 *  - Range queries: "give me last 50 messages in room X before timestamp T"
 *  - Cursor-based pagination (no OFFSET)
 */
@Document(collection = "chat_messages")
@CompoundIndexes({
    @CompoundIndex(name = "idx_msg_room_time",
                   def = "{'chatroom_id': 1, 'sent_at': -1}"),
    @CompoundIndex(name = "idx_msg_sender",
                   def = "{'sender_id': 1, 'sent_at': -1}")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChatMessage {

    @Id
    private String id;

    @Indexed
    @Field("chatroom_id")
    private UUID chatroomId;

    @Field("sender_id")
    private UUID senderId;

    @Field("sender_username")
    private String senderUsername;

    @Field("sender_avatar")
    private String senderAvatar;

    @Field("message_type")
    @Builder.Default
    private MessageType messageType = MessageType.TEXT;

    /** Main text content */
    @Field("content")
    private String content;

    /** For IMAGE / FILE / VIDEO messages */
    @Field("media_url")
    private String mediaUrl;

    @Field("media_type")
    private String mediaType;          // "image/png", "application/pdf", etc.

    @Field("file_name")
    private String fileName;

    @Field("file_size_bytes")
    private Long fileSizeBytes;

    /** For REPLY messages — reference to the parent message */
    @Field("reply_to_id")
    private String replyToId;

    @Field("reply_preview")
    private String replyPreview;      // first 100 chars of replied message (snapshot)

    /** Emoji reactions: [{"emoji": "👍", "count": 3, "user_ids": [...]}] */
    @Field("reactions")
    private List<MessageReaction> reactions;

    /** Users mentioned with @username */
    @Field("mentioned_user_ids")
    private List<UUID> mentionedUserIds;

    @Field("is_edited")
    @Builder.Default
    private Boolean isEdited = false;

    @Field("edited_at")
    private Instant editedAt;

    @Field("is_deleted")
    @Builder.Default
    private Boolean isDeleted = false;

    @Field("deleted_at")
    private Instant deletedAt;

    @Indexed
    @Field("sent_at")
    private Instant sentAt;

    // ── Nested: Reaction aggregate ────────────────────────────────────────────
    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MessageReaction {
        @Field("emoji")        private String      emoji;
        @Field("count")        private int         count;
        @Field("user_ids")     private List<UUID>  userIds;
    }

    public enum MessageType {
        TEXT,       // plain text
        IMAGE,      // uploaded image
        FILE,       // any file attachment
        VIDEO,      // uploaded video clip
        LINK,       // URL preview
        REPLY,      // reply to another message
        SYSTEM      // system event: "X joined", "X left", etc.
    }
}
