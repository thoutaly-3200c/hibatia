package com.collegeconnect.event.repository;
import com.collegeconnect.event.entity.Announcement;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    Page<Announcement> findByCommunityIdOrderByIsPinnedDescCreatedAtDesc(UUID communityId, Pageable p);
    Page<Announcement> findByContextTypeAndContextIdOrderByIsPinnedDescCreatedAtDesc(
        Announcement.Priority priority, UUID contextId, Pageable p);
}
