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

@Entity
@Table(name = "posts", indexes = {
    @Index(name = "idx_post_author",  columnList = "author_id"),
    @Index(name = "idx_post_context", columnList = "context_type,context_id"),
    @Index(name = "idx_post_community", columnList = "community_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Post {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    /** community this post belongs to */
    @Column(name = "community_id")
    private UUID communityId;

    /** polymorphic context: TOPIC, PROJECT, or GENERAL */
    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default
    private ContextType contextType = ContextType.GENERAL;

    /** ID of the topic/project if context is not GENERAL */
    @Column(name = "context_id")
    private UUID contextId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "post_tags", joinColumns = @JoinColumn(name = "post_id"))
    @Column(name = "tag")
    @Builder.Default
    private Set<String> tags = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "post_media_urls", joinColumns = @JoinColumn(name = "post_id"))
    @Column(name = "url")
    @Builder.Default
    private Set<String> mediaUrls = new HashSet<>();

    @Column(name = "like_count",    nullable = false) @Builder.Default private Long likeCount    = 0L;
    @Column(name = "comment_count", nullable = false) @Builder.Default private Long commentCount = 0L;
    @Column(name = "share_count",   nullable = false) @Builder.Default private Long shareCount   = 0L;
    @Column(name = "view_count",    nullable = false) @Builder.Default private Long viewCount    = 0L;

    @Column(name = "is_pinned",  nullable = false) @Builder.Default private Boolean isPinned  = false;
    @Column(name = "is_deleted", nullable = false) @Builder.Default private Boolean isDeleted  = false;

    @CreatedDate  @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum ContextType { GENERAL, TOPIC, PROJECT }
}
