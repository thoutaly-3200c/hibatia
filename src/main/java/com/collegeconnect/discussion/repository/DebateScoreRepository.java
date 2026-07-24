package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.DebateScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DebateScoreRepository extends JpaRepository<DebateScore, UUID> {
    Optional<DebateScore> findBySessionIdAndJudgeIdAndTeamCode(UUID sessionId, UUID judgeId, com.collegeconnect.discussion.entity.DebateTeam.TeamCode teamCode);
    @Query("SELECT ds.teamCode, SUM(ds.score) FROM DebateScore ds WHERE ds.session.id = :sessionId GROUP BY ds.teamCode")
    List<Object[]> sumScoresByTeam(UUID sessionId);
}
