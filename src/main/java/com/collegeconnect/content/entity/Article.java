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
@Table(name = "articles", indexes = {
    @Index(name = "idx_article_author", columnList = "author_id"),
    @Index(name = "idx_article_context", columnList = "context_type,context_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Article {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "cover_image_url")
    private String coverImageUrl;

    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String body;              // Markdown or rich text

    @Column(name = "read_time_minutes")
    private Integer readTimeMinutes;

    @Column(name = "community_id")
    private UUID communityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default
    private Post.ContextType contextType = Post.ContextType.GENERAL;

    @Column(name = "context_id")
    private UUID contextId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "article_tags", joinColumns = @JoinColumn(name = "article_id"))
    @Column(name = "tag")
    @Builder.Default
    private Set<String> tags = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ArticleStatus status = ArticleStatus.DRAFT;

    @Column(name = "like_count",    nullable = false) @Builder.Default private Long likeCount    = 0L;
    @Column(name = "comment_count", nullable = false) @Builder.Default private Long commentCount = 0L;
    @Column(name = "view_count",    nullable = false) @Builder.Default private Long viewCount    = 0L;

    @Column(name = "published_at") private Instant publishedAt;
    @CreatedDate  @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum ArticleStatus { DRAFT, PUBLISHED, ARCHIVED }
}
