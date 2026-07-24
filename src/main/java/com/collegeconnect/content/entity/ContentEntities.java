package com.collegeconnect.content.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Video
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "videos", indexes = {
    @Index(name = "idx_video_author", columnList = "author_id"),
    @Index(name = "idx_video_context", columnList = "context_type,context_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class Video {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 255) private String title;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "video_url", nullable = false) private String videoUrl;
    @Column(name = "thumbnail_url")         private String thumbnailUrl;
    @Column(name = "duration_seconds")      private Integer durationSeconds;
    @Column(name = "community_id")          private UUID communityId;

    @Enumerated(EnumType.STRING) @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default private Post.ContextType contextType = Post.ContextType.GENERAL;
    @Column(name = "context_id") private UUID contextId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "video_tags", joinColumns = @JoinColumn(name = "video_id"))
    @Column(name = "tag") @Builder.Default private Set<String> tags = new HashSet<>();

    @Column(name = "view_count",    nullable = false) @Builder.Default private Long viewCount   = 0L;
    @Column(name = "like_count",    nullable = false) @Builder.Default private Long likeCount   = 0L;
    @Column(name = "comment_count", nullable = false) @Builder.Default private Long commentCount = 0L;
    @Column(name = "is_deleted",    nullable = false) @Builder.Default private Boolean isDeleted = false;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;
}

// ─────────────────────────────────────────────────────────────────────────────
//  Resource (files, links, documents)
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "resources", indexes = {
    @Index(name = "idx_resource_author",  columnList = "author_id"),
    @Index(name = "idx_resource_context", columnList = "context_type,context_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class Resource {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 255) private String title;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "resource_url", nullable = false) private String resourceUrl;
    @Column(name = "file_type", length = 20) private String fileType; // PDF, LINK, DOC, ZIP
    @Column(name = "file_size_bytes")        private Long fileSizeBytes;
    @Column(name = "community_id")           private UUID communityId;

    @Enumerated(EnumType.STRING) @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default private Post.ContextType contextType = Post.ContextType.GENERAL;
    @Column(name = "context_id") private UUID contextId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "resource_tags", joinColumns = @JoinColumn(name = "resource_id"))
    @Column(name = "tag") @Builder.Default private Set<String> tags = new HashSet<>();

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    @Builder.Default private ResourceStatus status = ResourceStatus.PENDING;

    @Column(name = "download_count", nullable = false) @Builder.Default private Long downloadCount = 0L;
    @Column(name = "is_deleted",     nullable = false) @Builder.Default private Boolean isDeleted = false;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum ResourceStatus { PENDING, APPROVED, REJECTED }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Poll
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "polls")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class Poll {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 500) private String question;
    @Column(name = "community_id")          private UUID communityId;

    @Enumerated(EnumType.STRING) @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default private Post.ContextType contextType = Post.ContextType.GENERAL;
    @Column(name = "context_id") private UUID contextId;

    @Column(name = "allow_multiple", nullable = false) @Builder.Default private Boolean allowMultiple = false;
    @Column(name = "expires_at")     private Instant expiresAt;
    @Column(name = "is_closed",      nullable = false) @Builder.Default private Boolean isClosed = false;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
}

@Entity @Table(name = "poll_options")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class PollOption {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "poll_id", nullable = false) private Poll poll;
    @Column(nullable = false, length = 255) private String optionText;
    @Column(name = "vote_count", nullable = false) @Builder.Default private Long voteCount = 0L;
}

@Entity @Table(name = "poll_votes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class PollVote {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "poll_id",   nullable = false) private Poll poll;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "option_id", nullable = false) private PollOption option;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id",   nullable = false) private User user;
    @CreatedDate @Column(name = "voted_at", updatable = false, nullable = false) private Instant votedAt;
}

// ─────────────────────────────────────────────────────────────────────────────
//  Comment (polymorphic — can belong to post, article, video, resource)
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "comments", indexes = {
    @Index(name = "idx_comment_parent", columnList = "parent_type,parent_id"),
    @Index(name = "idx_comment_author", columnList = "author_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class Comment {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_id", nullable = false) private User author;
    @Column(columnDefinition = "TEXT", nullable = false) private String content;
    @Enumerated(EnumType.STRING) @Column(name = "parent_type", nullable = false, length = 20) private ParentType parentType;
    @Column(name = "parent_id", nullable = false) private UUID parentId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "reply_to_id") private Comment replyTo;
    @Column(name = "like_count",  nullable = false) @Builder.Default private Long likeCount  = 0L;
    @Column(name = "is_deleted",  nullable = false) @Builder.Default private Boolean isDeleted = false;
    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;
    public enum ParentType { POST, ARTICLE, VIDEO, RESOURCE }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Reaction (like/heart/etc on any content)
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "reactions", indexes = {
    @Index(name = "idx_reaction_target", columnList = "target_type,target_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
class Reaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Enumerated(EnumType.STRING) @Column(name = "target_type", nullable = false, length = 20) private TargetType targetType;
    @Column(name = "target_id", nullable = false) private UUID targetId;
    @Enumerated(EnumType.STRING) @Column(name = "reaction_type", nullable = false, length = 20)
    @Builder.Default private ReactionType reactionType = ReactionType.LIKE;
    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    public enum TargetType { POST, ARTICLE, VIDEO, RESOURCE, COMMENT }
    public enum ReactionType { LIKE, HEART, CLAP, INSIGHTFUL }
}
