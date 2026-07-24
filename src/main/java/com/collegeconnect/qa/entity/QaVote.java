package com.collegeconnect.qa.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Vote (on questions and answers)
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "qa_votes",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "target_type", "target_id"}))
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class QaVote {

    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING) @Column(name = "target_type", nullable = false, length = 10)
    private VoteTarget targetType;

    @Column(name = "target_id", nullable = false) private UUID targetId;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private VoteType voteType;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;

    public enum VoteTarget { QUESTION, ANSWER }
    public enum VoteType   { UP, DOWN }
}
