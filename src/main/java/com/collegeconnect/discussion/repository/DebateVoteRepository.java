package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateVoteRepository extends JpaRepository<DebateVote, UUID> {
    Optional<DebateVote> findBySessionIdAndUserId(UUID sessionId, UUID userId);
    @Query("SELECT dv.teamCode, COUNT(dv) FROM DebateVote dv WHERE dv.session.id = :sessionId GROUP BY dv.teamCode")
    List<Object[]> countVotesByTeam(UUID sessionId);
}
