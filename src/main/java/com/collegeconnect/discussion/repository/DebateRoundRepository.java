package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateRound;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateRoundRepository extends JpaRepository<DebateRound, UUID> {
    List<DebateRound> findBySessionIdOrderBySequenceAsc(UUID sessionId);
    Optional<DebateRound> findFirstBySessionIdAndStatusOrderBySequenceAsc(UUID sessionId, DebateRound.RoundStatus status);
    void deleteBySessionId(UUID sessionId);
}
