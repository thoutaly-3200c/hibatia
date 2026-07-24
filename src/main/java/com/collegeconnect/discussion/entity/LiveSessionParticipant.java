package com.collegeconnect.discussion.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  LiveSessionParticipant — who joined which live session
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "live_session_participants")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LiveSessionParticipant {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private LiveSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ParticipantRole role = ParticipantRole.VIEWER;

    @Column(name = "joined_at")  private Instant joinedAt;
    @Column(name = "left_at")    private Instant leftAt;

    /** Whether this participant's hand is raised (waiting to speak) */
    @Column(name = "hand_raised", nullable = false) @Builder.Default private Boolean handRaised = false;

    /** Whether the host has muted this participant */
    @Column(name = "is_muted", nullable = false) @Builder.Default private Boolean isMuted = false;

    public enum ParticipantRole { HOST, CO_HOST, MODERATOR, SPEAKER, DEBATER, JUDGE, VIEWER }
}
