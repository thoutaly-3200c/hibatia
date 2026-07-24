package com.collegeconnect.discussion.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "debate_sessions")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DebateSession {

    @Id
    @Column(name = "session_id")
    private UUID sessionId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "session_id")
    private LiveSession session;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private DebateStatus status = DebateStatus.SETUP;

    @Enumerated(EnumType.STRING)
    @Column(name = "scoring_method", nullable = false, length = 20)
    @Builder.Default
    private ScoringMethod scoringMethod = ScoringMethod.MIXED;

    @Column(name = "audience_voting_enabled", nullable = false)
    @Builder.Default
    private Boolean audienceVotingEnabled = true;

    @Column(name = "reactions_enabled", nullable = false)
    @Builder.Default
    private Boolean reactionsEnabled = true;

    @Column(name = "questions_enabled", nullable = false)
    @Builder.Default
    private Boolean questionsEnabled = false;

    @Column(name = "current_round_id")
    private UUID currentRoundId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @CreatedDate
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public enum DebateStatus { SETUP, LIVE, PAUSED, ENDED, ABORTED }
    public enum ScoringMethod { JUDGE_ONLY, AUDIENCE_ONLY, MIXED }
}
