package com.collegeconnect.topic.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "topic_modules", indexes = {
    @Index(name = "idx_module_topic", columnList = "topic_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TopicModule {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(nullable = false, length = 200) private String title;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "order_index", nullable = false) @Builder.Default private Integer orderIndex = 0;
    @Column(name = "is_free",     nullable = false) @Builder.Default private Boolean isFree = true;

    // Module content counts (denormalized for speed)
    @Column(name = "video_count",    nullable = false) @Builder.Default private Long videoCount    = 0L;
    @Column(name = "article_count",  nullable = false) @Builder.Default private Long articleCount  = 0L;
    @Column(name = "resource_count", nullable = false) @Builder.Default private Long resourceCount = 0L;

    @Column(name = "is_active", nullable = false) @Builder.Default private Boolean isActive = true;

    @CreatedDate    @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)                  private Instant updatedAt;
}
