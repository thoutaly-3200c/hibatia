package com.collegeconnect.project.repository;
import com.collegeconnect.project.entity.Project;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID> {
    Page<Project> findByCommunityIdOrderByCreatedAtDesc(UUID communityId, Pageable p);
    Page<Project> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId, Pageable p);
    Page<Project> findByStatus(Project.ProjectStatus status, Pageable p);
    @Modifying @Query("UPDATE Project p SET p.contributorCount = p.contributorCount + :d WHERE p.id = :id")
    void incrementContributors(UUID id, long d);
}
