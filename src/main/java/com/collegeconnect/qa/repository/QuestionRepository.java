package com.collegeconnect.qa.repository;
import com.collegeconnect.qa.entity.Question;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface QuestionRepository extends JpaRepository<Question, UUID> {
    Page<Question> findByCommunityIdAndIsDeletedFalseOrderByCreatedAtDesc(UUID communityId, Pageable p);
    Page<Question> findByContextTypeAndContextIdAndIsDeletedFalse(Question.ContextType type, UUID contextId, Pageable p);
    @Modifying @Query("UPDATE Question q SET q.voteScore = q.voteScore + :d WHERE q.id = :id") void updateVoteScore(UUID id, long d);
    @Modifying @Query("UPDATE Question q SET q.answerCount = q.answerCount + :d WHERE q.id = :id") void updateAnswerCount(UUID id, long d);
    @Modifying @Query("UPDATE Question q SET q.viewCount = q.viewCount + 1 WHERE q.id = :id") void incrementViews(UUID id);
}
