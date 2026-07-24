package com.collegeconnect.qa.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Answer
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "answers", indexes = {
    @Index(name = "idx_answer_question", columnList = "question_id"),
    @Index(name = "idx_answer_author",   columnList = "author_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public   class  Answer {

    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(columnDefinition = "TEXT", nullable = false) private String body;

    @Column(name = "vote_score",    nullable = false) @Builder.Default private Long voteScore   = 0L;
    @Column(name = "is_accepted",   nullable = false) @Builder.Default private Boolean isAccepted = false;
    @Column(name = "is_deleted",    nullable = false) @Builder.Default private Boolean isDeleted  = false;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;
}
