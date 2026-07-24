package com.collegeconnect.qa.repository;
import com.collegeconnect.qa.entity.Answer;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface AnswerRepository extends JpaRepository<Answer, UUID> {
    Page<Answer> findByQuestionIdAndIsDeletedFalseOrderByIsAcceptedDescVoteScoreDesc(UUID questionId, Pageable p);
    @Modifying @Query("UPDATE Answer a SET a.voteScore = a.voteScore + :d WHERE a.id = :id") void updateVoteScore(UUID id, long d);
}
