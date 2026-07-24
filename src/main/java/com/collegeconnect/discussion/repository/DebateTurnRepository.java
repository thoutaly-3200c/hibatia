package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateTurn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateTurnRepository extends JpaRepository<DebateTurn, UUID> {
    List<DebateTurn> findByRoundIdOrderByOrderIndexAsc(UUID roundId);
    Optional<DebateTurn> findFirstByRoundIdAndStatusOrderByOrderIndexAsc(UUID roundId, DebateTurn.TurnStatus status);
    List<DebateTurn> findBySessionIdOrderByOrderIndexAsc(UUID sessionId);
    void deleteBySessionId(UUID sessionId);
}
