package com.collegeconnect.topic.repository;
import com.collegeconnect.topic.entity.Topic;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.Optional; import java.util.UUID;

@Repository
public interface TopicRepository extends JpaRepository<Topic, UUID> {
    Page<Topic> findByCommunityIdAndIsActiveTrue(UUID communityId, Pageable p);
    Optional<Topic> findBySlug(String slug);
    @Modifying @Query("UPDATE Topic t SET t.followerCount = t.followerCount + :d WHERE t.id = :id") void incrementFollowers(UUID id, long d);
    @Modifying @Query("UPDATE Topic t SET t.moduleCount = t.moduleCount + 1 WHERE t.id = :id") void incrementModuleCount(UUID id);
}
