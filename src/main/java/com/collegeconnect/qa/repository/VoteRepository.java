package com.collegeconnect.qa.repository;
import com.collegeconnect.qa.entity.QaVote;
import org.springframework.data.jpa.repository.*; import org.springframework.stereotype.Repository;
import java.util.Optional; import java.util.UUID;

@Repository
public interface VoteRepository extends JpaRepository<QaVote, UUID> {
    Optional<QaVote> findByUserIdAndTargetTypeAndTargetId(UUID userId, QaVote.VoteTarget targetType, UUID targetId);
}
