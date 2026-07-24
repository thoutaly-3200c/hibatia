package com.collegeconnect.event.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Event
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "events", indexes = {
    @Index(name = "idx_event_community", columnList = "community_id"),
    @Index(name = "idx_event_start",     columnList = "start_time"),
    @Index(name = "idx_event_context",   columnList = "context_type,context_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Event {

    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    @Column(nullable = false, length = 255) private String title;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "cover_url")             private String coverUrl;
    @Column(name = "community_id")          private UUID communityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context_type", nullable = false, length = 20)
    @Builder.Default private EventContextType contextType = EventContextType.GENERAL;
    @Column(name = "context_id") private UUID contextId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    @Builder.Default private EventType eventType = EventType.ONLINE;

    @Column(name = "start_time", nullable = false) private Instant startTime;
    @Column(name = "end_time",   nullable = false) private Instant endTime;

    @Column(name = "location_name")  private String locationName;   // Physical location name
    @Column(name = "meeting_url")    private String meetingUrl;     // Zoom / Google Meet / etc.
    @Column(name = "max_attendees")  private Integer maxAttendees;
    @Column(name = "attendee_count", nullable = false) @Builder.Default private Long attendeeCount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default private EventStatus status = EventStatus.UPCOMING;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum EventType        { ONLINE, IN_PERSON, HYBRID }
    public enum EventStatus      { UPCOMING, LIVE, COMPLETED, CANCELLED }
    public enum EventContextType { GENERAL, TOPIC, PROJECT }
}

