package com.collegeconnect.notification.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.UUID;

/**
 * In-app notifications — stored in MongoDB.
 * Each document is one notification for one user.
 */
@Document(collection = "notifications")
@CompoundIndex(name = "idx_notif_user_read", def = "{'recipient_id': 1, 'is_read': 1, 'created_at': -1}")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {

    @Id private String id;

    @Indexed
    @Field("recipient_id")
    private UUID recipientId;

    @Field("actor_id")
    private UUID actorId;

    @Field("actor_username")
    private String actorUsername;

    @Field("actor_avatar")
    private String actorAvatar;

    @Field("notification_type")
    private NotificationType notificationType;

    /** Human-readable message shown in the notification bell */
    @Field("message")
    private String message;

    /** Deep-link to the relevant content */
    @Field("link")
    private String link;

    @Field("entity_type")
    private String entityType;

    @Field("entity_id")
    private UUID entityId;

    @Indexed
    @Field("is_read")
    @Builder.Default
    private Boolean isRead = false;

    @Indexed
    @Field("created_at")
    private Instant createdAt;

    public enum NotificationType {
        NEW_FOLLOWER,
        POST_LIKED,
        POST_COMMENTED,
        ANSWER_ACCEPTED,
        ANSWER_UPVOTED,
        QUESTION_ANSWERED,
        MENTION,
        PROJECT_INVITE,
        PROJECT_UPDATE,
        COMMUNITY_INVITE,
        EVENT_REMINDER,
        VERIFICATION_APPROVED,
        VERIFICATION_REJECTED,
        ANNOUNCEMENT
    }
}
