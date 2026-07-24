package com.collegeconnect.event.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Announcement
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "announcements", indexes = {
    @Index(name = "idx_ann_community", columnList = "community_id"),
    @Index(name = "idx_ann_context",   columnList = "context_type,context_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Announcement {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_id", nullable = false) private User author;
    @Column(nullable = false, length = 255) private String title;
    @Column(columnDefinition = "TEXT", nullable = false) private String body;
    @Column(name = "community_id") private UUID communityId;
    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default private Event.EventContextType contextType = Event.EventContextType.GENERAL;
    @Column(name = "context_id") private UUID contextId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    @Builder.Default private Priority priority = Priority.NORMAL;
    @Column(name = "is_pinned", nullable = false) @Builder.Default private Boolean isPinned = false;
    @Column(name = "expires_at") private Instant expiresAt;
    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;
    public enum Priority { LOW, NORMAL, HIGH, URGENT }
}
