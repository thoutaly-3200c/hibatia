package com.collegeconnect.project.repository;
import com.collegeconnect.project.entity.ProjectMilestone;
import org.springframework.data.jpa.repository.*; import org.springframework.stereotype.Repository;
import java.util.List; import java.util.UUID;

@Repository
public interface MilestoneRepository extends JpaRepository<ProjectMilestone, UUID> {
    List<ProjectMilestone> findByProjectIdOrderByOrderIndex(UUID projectId);
}
