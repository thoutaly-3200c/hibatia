package com.collegeconnect.topic.repository;
import com.collegeconnect.topic.entity.TopicModule;
import org.springframework.data.jpa.repository.*; import org.springframework.stereotype.Repository;
import java.util.List; import java.util.UUID;

@Repository
public interface TopicModuleRepository extends JpaRepository<TopicModule, UUID> {
    List<TopicModule> findByTopicIdAndIsActiveTrueOrderByOrderIndex(UUID topicId);
}
