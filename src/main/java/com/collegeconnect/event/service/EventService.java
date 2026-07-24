package com.collegeconnect.event.service;

import com.collegeconnect.event.entity.*; import com.collegeconnect.event.repository.*;
import com.collegeconnect.user.entity.User; import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*; import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class EventService {
    private final EventRepository        eventRepo;
    private final EventAttendeeRepository attendeeRepo;
    private final AnnouncementRepository  announcementRepo;
    private final UserRepository          userRepo;

    @Transactional
    public Event create(UUID organizerId, String title, String description, UUID communityId,
                        Event.EventType type, Instant start, Instant end,
                        String locationName, String meetingUrl, Integer maxAttendees) {
        User organizer = findUser(organizerId);
        return eventRepo.save(Event.builder().organizer(organizer).title(title)
            .description(description).communityId(communityId).eventType(type)
            .startTime(start).endTime(end).locationName(locationName)
            .meetingUrl(meetingUrl).maxAttendees(maxAttendees).build());
    }

    @Transactional
    public void rsvp(UUID eventId, UUID userId, EventAttendee.RsvpStatus status) {
        Event event = findEvent(eventId);
        if (event.getStatus() == Event.EventStatus.CANCELLED)
            throw new BadRequestException("Event is cancelled");
        if (event.getMaxAttendees() != null && event.getAttendeeCount() >= event.getMaxAttendees()
                && status == EventAttendee.RsvpStatus.GOING)
            throw new BadRequestException("Event is full");

        User user = findUser(userId);
        attendeeRepo.findByEventIdAndUserId(eventId, userId).ifPresentOrElse(
            existing -> { existing.setStatus(status); attendeeRepo.save(existing); },
            () -> {
                attendeeRepo.save(EventAttendee.builder().event(event).user(user)
                    .status(status).registeredAt(Instant.now()).build());
                if (status == EventAttendee.RsvpStatus.GOING)
                    eventRepo.updateAttendees(eventId, 1);
            }
        );
    }

    @Transactional
    public Announcement announce(UUID authorId, String title, String body, UUID communityId,
                                  Announcement.Priority priority, boolean pinned) {
        User author = findUser(authorId);
        return announcementRepo.save(Announcement.builder().author(author).title(title)
            .body(body).communityId(communityId).priority(priority).isPinned(pinned).build());
    }

    @Transactional(readOnly=true)
    public Page<Event> getUpcoming(UUID communityId, int page, int size) {
        return eventRepo.findByCommunityIdAndStatusNotOrderByStartTimeAsc(
            communityId, Event.EventStatus.CANCELLED, PageRequest.of(page, size));
    }

    @Transactional(readOnly=true)
    public Page<Announcement> getAnnouncements(UUID communityId, int page, int size) {
        return announcementRepo.findByCommunityIdOrderByIsPinnedDescCreatedAtDesc(
            communityId, PageRequest.of(page, size));
    }

    @Transactional(readOnly=true)
    public Event getById(UUID id) { return findEvent(id); }

    @Transactional
    public void cancel(UUID eventId, UUID userId) {
        Event e = findEvent(eventId);
        if (!e.getOrganizer().getId().equals(userId)) throw new ForbiddenException("Not the organizer");
        e.setStatus(Event.EventStatus.CANCELLED);
        eventRepo.save(e);
    }

    private Event findEvent(UUID id) {
        return eventRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }
    private User findUser(UUID id) {
        return userRepo.findActiveById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
