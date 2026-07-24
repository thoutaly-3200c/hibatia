package com.collegeconnect.discussion.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Chatroom — persisted in MySQL.
 *
 * A chatroom can belong to:
 *  - A TOPIC   (study group for a learning topic)
 *  - A PROJECT (collaboration room for a project)
 *  - GENERAL   (community-wide open chat)
 *
 *  Messages are stored in MongoDB (ChatMessage).
 *  Real-time delivery uses WebSocket + Redis Pub/Sub.
 */
@Entity
@Table(name = "chatrooms", indexes = {
    @Index(name = "idx_chatroom_context",   columnList = "context_type,context_id"),
    @Index(name = "idx_chatroom_community", columnList = "community_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Chatroom {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /** Community this chatroom belongs to */
    @Column(name = "community_id")
    private UUID communityId;

    /** Polymorphic owner context */
    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default
    private ChatContext contextType = ChatContext.GENERAL;

    /** ID of the owning topic / project if context is not GENERAL */
    @Column(name = "context_id")
    private UUID contextId;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, length = 20)
    @Builder.Default
    private RoomType roomType = RoomType.GROUP;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    /** Snapshot of last message for preview in room list */
    @Column(name = "last_message_preview", length = 200)
    private String lastMessagePreview;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    @Column(name = "member_count", nullable = false)
    @Builder.Default
    private Long memberCount = 0L;

    @Column(name = "is_archived", nullable = false)
    @Builder.Default
    private Boolean isArchived = false;

    @CreatedDate
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public enum ChatContext { GENERAL, TOPIC, PROJECT }
    public enum RoomType    { GROUP, DIRECT, STUDY_GROUP }
}
