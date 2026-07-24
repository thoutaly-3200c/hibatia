package com.collegeconnect.discussion.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * LiveSession — a scheduled or on-demand live broadcast.
 *
 * Use-cases: lectures, workshops, live Q&A, live coding.
 * Backed by a dedicated chatroom created automatically on start.
 * Stream URL points to an external service (e.g. Agora, Livekit, Jitsi).
 */
@Entity
@Table(name = "live_sessions", indexes = {
    @Index(name = "idx_live_host",      columnList = "host_id"),
    @Index(name = "idx_live_context",   columnList = "context_type,context_id"),
    @Index(name = "idx_live_community", columnList = "community_id"),
    @Index(name = "idx_live_status",    columnList = "status")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class LiveSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "host_id", nullable = false)
    private User host;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "community_id")
    private UUID communityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default
    private Chatroom.ChatContext contextType = Chatroom.ChatContext.GENERAL;

    @Column(name = "context_id")
    private UUID contextId;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 20)
    @Builder.Default
    private SessionType sessionType = SessionType.LECTURE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SessionStatus status = SessionStatus.SCHEDULED;

    /** External stream token / channel name (Agora / Livekit) */
    @Column(name = "stream_channel")
    private String streamChannel;

    /** Public join URL for viewers */
    @Column(name = "join_url")
    private String joinUrl;

    /** Playback URL after session ends (recorded stream) */
    @Column(name = "recording_url")
    private String recordingUrl;

    /** Linked chatroom created when session starts */
    @Column(name = "chatroom_id")
    private UUID chatroomId;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "peak_viewers",     nullable = false) @Builder.Default private Integer peakViewers  = 0;
    @Column(name = "total_viewers",    nullable = false) @Builder.Default private Integer totalViewers = 0;
    @Column(name = "current_viewers",  nullable = false) @Builder.Default private Integer currentViewers = 0;

    /** Viewers can raise hand (queued for Q&A) */
    @Column(name = "hand_raise_enabled", nullable = false) @Builder.Default private Boolean handRaiseEnabled = true;

    /** Only approved viewers can speak */
    @Column(name = "is_public", nullable = false) @Builder.Default private Boolean isPublic = true;

    @Column(name = "max_viewers")
    private Integer maxViewers;

    @CreatedDate    @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)                  private Instant updatedAt;

    public enum SessionType   { LECTURE, WORKSHOP, QA_SESSION, LIVE_CODING, STUDY_GROUP, DEBATE }
    public enum SessionStatus { SCHEDULED, LIVE, ENDED, CANCELLED }
}
