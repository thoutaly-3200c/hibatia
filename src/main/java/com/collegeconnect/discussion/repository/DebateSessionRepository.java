package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DebateSessionRepository extends JpaRepository<DebateSession, UUID> {
}
