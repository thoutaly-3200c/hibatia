package com.collegeconnect.topic.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Topic  — e.g. "Machine Learning", "Data Structures"
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "topics", indexes = {
    @Index(name = "idx_topic_community", columnList = "community_id"),
    @Index(name = "idx_topic_slug",      columnList = "slug", unique = true)
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Topic {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private com.collegeconnect.community.entity.Community community;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, unique = true, length = 200) private String slug;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "cover_url")             private String coverUrl;
    @Column(name = "difficulty_level", length = 20) private String difficultyLevel; // BEGINNER, INTERMEDIATE, ADVANCED

    @Column(name = "follower_count",  nullable = false) @Builder.Default private Long followerCount = 0L;
    @Column(name = "module_count",    nullable = false) @Builder.Default private Long moduleCount   = 0L;
    @Column(name = "is_active",       nullable = false) @Builder.Default private Boolean isActive   = true;

    @CreatedDate    @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)                  private Instant updatedAt;
}

// ─────────────────────────────────────────────────────────────────────────────
//  TopicFollower
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "topic_followers")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class TopicFollower {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "topic_id",  nullable = false) private Topic topic;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id",   nullable = false) private User user;
    @CreatedDate @Column(name = "followed_at", updatable = false, nullable = false)       private Instant followedAt;
}
