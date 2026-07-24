package com.collegeconnect.event.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  EventAttendee (RSVP)
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "event_attendees")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventAttendee {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "event_id", nullable = false) private Event event;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id",  nullable = false) private User user;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    @Builder.Default private RsvpStatus status = RsvpStatus.GOING;
    @CreatedDate @Column(name = "registered_at", updatable = false, nullable = false) private Instant registeredAt;
    public enum RsvpStatus { GOING, MAYBE, NOT_GOING }
}
