package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateInvite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateInviteRepository extends JpaRepository<DebateInvite, UUID> {
    Optional<DebateInvite> findBySessionIdAndUserId(UUID sessionId, UUID userId);
    boolean existsBySessionIdAndUserId(UUID sessionId, UUID userId);
}
