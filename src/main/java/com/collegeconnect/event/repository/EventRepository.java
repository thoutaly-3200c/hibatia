package com.collegeconnect.event.repository;
import com.collegeconnect.event.entity.Event;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.time.Instant; import java.util.UUID;

@Repository
public interface EventRepository extends JpaRepository<Event, UUID> {
    Page<Event> findByCommunityIdAndStatusNotOrderByStartTimeAsc(UUID communityId, Event.EventStatus status, Pageable p);
    Page<Event> findByStartTimeAfterAndStatusOrderByStartTimeAsc(Instant after, Event.EventStatus status, Pageable p);
    @Modifying @Query("UPDATE Event e SET e.attendeeCount = e.attendeeCount + :d WHERE e.id = :id") void updateAttendees(UUID id, long d);
}
