package com.collegeconnect.project.service;

import com.collegeconnect.project.entity.*;
import com.collegeconnect.project.repository.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class ProjectService {

    private final ProjectRepository     projectRepo;
    private final ContributorRepository contributorRepo;
    private final MilestoneRepository   milestoneRepo;
    private final UserRepository        userRepo;

    // ── Create Project ────────────────────────────────────────────────────────
    @Transactional
    public Project create(UUID ownerId, String name, String description,
                          Project.ProjectType type, UUID communityId,
                          String repoUrl, String demoUrl, Set<String> tags) {
        User owner = findUser(ownerId);
        Project project = Project.builder()
                .owner(owner).name(name).description(description)
                .projectType(type).communityId(communityId)
                .repoUrl(repoUrl).demoUrl(demoUrl)
                .tags(tags != null ? tags : Set.of())
                .contributorCount(1L)
                .build();
        projectRepo.save(project);

        // Auto-add owner as contributor
        contributorRepo.save(ProjectContributor.builder()
                .project(project).user(owner)
                .role(ProjectContributor.ContributorRole.OWNER)
                .contribution("Project owner")
                .joinedAt(Instant.now()).build());

        return project;
    }

    // ── Update Project ────────────────────────────────────────────────────────
    @Transactional
    public Project update(UUID projectId, UUID userId, String name, String description,
                          Project.ProjectStatus status, String repoUrl, String demoUrl) {
        Project p = findProject(projectId);
        requireOwnerOrCoOwner(projectId, userId);
        if (name        != null) p.setName(name);
        if (description != null) p.setDescription(description);
        if (status      != null) p.setStatus(status);
        if (repoUrl     != null) p.setRepoUrl(repoUrl);
        if (demoUrl     != null) p.setDemoUrl(demoUrl);
        return projectRepo.save(p);
    }

    // ── Invite / Add Contributor ──────────────────────────────────────────────
    @Transactional
    public void addContributor(UUID projectId, UUID ownerId, UUID newUserId, String contribution) {
        requireOwnerOrCoOwner(projectId, ownerId);
        Project project = findProject(projectId);
        if (contributorRepo.existsByProjectIdAndUserId(projectId, newUserId))
            throw new ConflictException("User is already a contributor");
        User newUser = findUser(newUserId);
        contributorRepo.save(ProjectContributor.builder()
                .project(project).user(newUser)
                .role(ProjectContributor.ContributorRole.CONTRIBUTOR)
                .contribution(contribution)
                .joinedAt(Instant.now()).build());
        projectRepo.incrementContributors(projectId, 1);
    }

    // ── Remove Contributor ────────────────────────────────────────────────────
    @Transactional
    public void removeContributor(UUID projectId, UUID ownerId, UUID targetId) {
        requireOwnerOrCoOwner(projectId, ownerId);
        ProjectContributor c = contributorRepo.findByProjectIdAndUserId(projectId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Contributor not found"));
        if (c.getRole() == ProjectContributor.ContributorRole.OWNER)
            throw new BadRequestException("Cannot remove project owner");
        contributorRepo.delete(c);
        projectRepo.incrementContributors(projectId, -1);
    }

    // ── Milestones ────────────────────────────────────────────────────────────
    @Transactional
    public ProjectMilestone addMilestone(UUID projectId, UUID userId, String title,
                                         String description, Instant dueDate, int order) {
        requireOwnerOrCoOwner(projectId, userId);
        Project project = findProject(projectId);
        return milestoneRepo.save(ProjectMilestone.builder()
                .project(project).title(title).description(description)
                .dueDate(dueDate).orderIndex(order).build());
    }

    @Transactional
    public ProjectMilestone updateMilestoneStatus(UUID milestoneId, UUID userId,
                                                   ProjectMilestone.MilestoneStatus status) {
        ProjectMilestone m = milestoneRepo.findById(milestoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Milestone not found"));
        requireOwnerOrCoOwner(m.getProject().getId(), userId);
        m.setStatus(status);
        if (status == ProjectMilestone.MilestoneStatus.COMPLETED) m.setCompletedAt(Instant.now());
        return milestoneRepo.save(m);
    }

    // ── Queries ───────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<Project> getByCommunity(UUID communityId, int page, int size) {
        return projectRepo.findByCommunityIdOrderByCreatedAtDesc(communityId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Project> getByOwner(UUID ownerId, int page, int size) {
        return projectRepo.findByOwnerIdOrderByCreatedAtDesc(ownerId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Project> getSeeking(int page, int size) {
        return projectRepo.findByStatus(Project.ProjectStatus.SEEKING_CONTRIBUTORS, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Project getById(UUID id) {
        return findProject(id);
    }

    @Transactional(readOnly = true)
    public List<ProjectContributor> getContributors(UUID projectId) {
        return contributorRepo.findByProjectId(projectId);
    }

    @Transactional(readOnly = true)
    public List<ProjectMilestone> getMilestones(UUID projectId) {
        return milestoneRepo.findByProjectIdOrderByOrderIndex(projectId);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private Project findProject(UUID id) {
        return projectRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void requireOwnerOrCoOwner(UUID projectId, UUID userId) {
        boolean ok = contributorRepo.existsByProjectIdAndUserIdAndRoleIn(
                projectId, userId,
                List.of(ProjectContributor.ContributorRole.OWNER, ProjectContributor.ContributorRole.CO_OWNER));
        if (!ok) throw new ForbiddenException("Only project owner can perform this action");
    }
}
