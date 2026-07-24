package com.collegeconnect.discussion.repository;
import com.collegeconnect.discussion.entity.Chatroom; import com.collegeconnect.discussion.entity.LiveSession;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface LiveSessionRepository extends JpaRepository<LiveSession, UUID> {
    Page<LiveSession> findByCommunityIdAndStatusOrderByScheduledAtAsc(UUID communityId, LiveSession.SessionStatus status, Pageable p);
    Page<LiveSession> findByContextTypeAndContextIdAndStatus(Chatroom.ChatContext type, UUID contextId, LiveSession.SessionStatus status, Pageable p);
    Page<LiveSession> findByStatusOrderByScheduledAtAsc(LiveSession.SessionStatus status, Pageable p);
    @Modifying @Query("UPDATE LiveSession ls SET ls.currentViewers = ls.currentViewers + :delta WHERE ls.id = :id") void updateCurrentViewers(UUID id, int delta);
    @Modifying @Query("UPDATE LiveSession ls SET ls.peakViewers = :peak WHERE ls.id = :id AND ls.peakViewers < :peak") void updatePeakViewers(UUID id, int peak);
    @Modifying @Query("UPDATE LiveSession ls SET ls.totalViewers = ls.totalViewers + 1 WHERE ls.id = :id") void incrementTotalViewers(UUID id);
}
