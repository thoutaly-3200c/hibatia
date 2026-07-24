package com.collegeconnect.event.repository;
import com.collegeconnect.event.entity.EventAttendee;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.Optional; import java.util.UUID;

@Repository
public interface EventAttendeeRepository extends JpaRepository<EventAttendee, UUID> {
    Optional<EventAttendee> findByEventIdAndUserId(UUID eventId, UUID userId);
    boolean existsByEventIdAndUserId(UUID eventId, UUID userId);
    Page<EventAttendee> findByEventId(UUID eventId, Pageable p);
}
