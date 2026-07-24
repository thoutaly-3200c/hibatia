package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateJudge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateJudgeRepository extends JpaRepository<DebateJudge, UUID> {
    Optional<DebateJudge> findBySessionIdAndUserId(UUID sessionId, UUID userId);
    boolean existsBySessionIdAndUserId(UUID sessionId, UUID userId);
    List<DebateJudge> findBySessionId(UUID sessionId);
    void deleteBySessionIdAndUserId(UUID sessionId, UUID userId);
}
