package com.collegeconnect.project.repository;
import com.collegeconnect.project.entity.ProjectContributor;
import org.springframework.data.jpa.repository.*; import org.springframework.stereotype.Repository;
import java.util.*; import java.util.UUID;

@Repository
public interface ContributorRepository extends JpaRepository<ProjectContributor, ProjectContributor.ContributorId> {
    List<ProjectContributor> findByProjectId(UUID projectId);
    Optional<ProjectContributor> findByProjectIdAndUserId(UUID projectId, UUID userId);
    boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);
    boolean existsByProjectIdAndUserIdAndRoleIn(UUID projectId, UUID userId, List<ProjectContributor.ContributorRole> roles);
}
