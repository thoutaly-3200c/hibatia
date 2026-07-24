package com.collegeconnect.discussion.repository;
import com.collegeconnect.discussion.entity.LiveSessionParticipant;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.List; import java.util.Optional; import java.util.UUID;

@Repository
public interface LiveSessionParticipantRepository extends JpaRepository<LiveSessionParticipant, UUID> {
    Optional<LiveSessionParticipant> findBySessionIdAndUserId(UUID sessionId, UUID userId);
    boolean existsBySessionIdAndUserId(UUID sessionId, UUID userId);
    Page<LiveSessionParticipant> findBySessionIdAndLeftAtIsNull(UUID sessionId, Pageable p);
    @Query("SELECT lsp FROM LiveSessionParticipant lsp WHERE lsp.session.id = :sessionId AND lsp.handRaised = true AND lsp.leftAt IS NULL ORDER BY lsp.joinedAt ASC")
    List<LiveSessionParticipant> findRaisedHands(UUID sessionId);
}
