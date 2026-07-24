package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateDebater;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateDebaterRepository extends JpaRepository<DebateDebater, UUID> {
    Optional<DebateDebater> findBySessionIdAndUserId(UUID sessionId, UUID userId);
    boolean existsBySessionIdAndUserId(UUID sessionId, UUID userId);
    List<DebateDebater> findBySessionId(UUID sessionId);
    void deleteBySessionIdAndUserId(UUID sessionId, UUID userId);
}
