package com.collegeconnect.event.controller;
import com.collegeconnect.event.entity.*; import com.collegeconnect.event.service.EventService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import lombok.*; import org.springframework.data.domain.Page;
import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.time.Instant; import java.util.UUID;

@RestController @RequiredArgsConstructor
public class EventController {
    private final EventService svc;

    @PostMapping("/events")
    public ResponseEntity<Event> create(@AuthenticationPrincipal UserDetails me, @Valid @RequestBody CreateEventReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(
            UUID.fromString(me.getUsername()), req.getTitle(), req.getDescription(), req.getCommunityId(),
            req.getType(), req.getStartTime(), req.getEndTime(), req.getLocationName(),
            req.getMeetingUrl(), req.getMaxAttendees()));
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<Event> get(@PathVariable UUID id) { return ResponseEntity.ok(svc.getById(id)); }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<MessageResponse> cancel(@AuthenticationPrincipal UserDetails me, @PathVariable UUID id) {
        svc.cancel(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Event cancelled"));
    }

    @GetMapping("/communities/{communityId}/events")
    public ResponseEntity<Page<Event>> list(@PathVariable UUID communityId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getUpcoming(communityId, page, size));
    }

    @PostMapping("/events/{id}/rsvp")
    public ResponseEntity<MessageResponse> rsvp(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @RequestParam EventAttendee.RsvpStatus status) {
        svc.rsvp(id, UUID.fromString(me.getUsername()), status);
        return ResponseEntity.ok(new MessageResponse("RSVP recorded: " + status));
    }

    @PostMapping("/announcements")
    public ResponseEntity<Announcement> announce(@AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody CreateAnnouncementReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.announce(
            UUID.fromString(me.getUsername()), req.getTitle(), req.getBody(),
            req.getCommunityId(), req.getPriority(), req.isPinned()));
    }

    @GetMapping("/communities/{communityId}/announcements")
    public ResponseEntity<Page<Announcement>> announcements(@PathVariable UUID communityId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getAnnouncements(communityId, page, size));
    }

    @Data static class CreateEventReq {
        @NotBlank @Size(max=255) String title; @Size(max=2000) String description;
        UUID communityId; Event.EventType type;
        @NotNull Instant startTime; @NotNull Instant endTime;
        String locationName; String meetingUrl; Integer maxAttendees;
    }
    @Data static class CreateAnnouncementReq {
        @NotBlank @Size(max=255) String title; @NotBlank String body;
        UUID communityId; Announcement.Priority priority; boolean pinned;
    }
}
