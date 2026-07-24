package com.collegeconnect.qa.entity;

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
//  Question
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "questions", indexes = {
    @Index(name = "idx_question_author",  columnList = "author_id"),
    @Index(name = "idx_question_context", columnList = "context_type,context_id"),
    @Index(name = "idx_question_community", columnList = "community_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Question {

    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false, length = 500) private String title;
    @Column(columnDefinition = "TEXT", nullable = false) private String body;

    @Column(name = "community_id") private UUID communityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default private ContextType contextType = ContextType.GENERAL;

    @Column(name = "context_id") private UUID contextId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "question_tags", joinColumns = @JoinColumn(name = "question_id"))
    @Column(name = "tag") @Builder.Default private Set<String> tags = new HashSet<>();

    @Column(name = "answer_count",  nullable = false) @Builder.Default private Long answerCount  = 0L;
    @Column(name = "view_count",    nullable = false) @Builder.Default private Long viewCount    = 0L;
    @Column(name = "vote_score",    nullable = false) @Builder.Default private Long voteScore    = 0L;
    @Column(name = "is_answered",   nullable = false) @Builder.Default private Boolean isAnswered = false;
    @Column(name = "is_closed",     nullable = false) @Builder.Default private Boolean isClosed   = false;
    @Column(name = "is_deleted",    nullable = false) @Builder.Default private Boolean isDeleted  = false;

    @Column(name = "accepted_answer_id") private UUID acceptedAnswerId;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum ContextType { GENERAL, TOPIC, PROJECT }
}

