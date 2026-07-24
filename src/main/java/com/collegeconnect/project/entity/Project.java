package com.collegeconnect.project.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Project
// ─────────────────────────────────────────────────────────────────────────────
@Entity
@Table(name = "projects", indexes = {
    @Index(name = "idx_project_community", columnList = "community_id"),
    @Index(name = "idx_project_owner",     columnList = "owner_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Project {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 200) private String name;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "cover_url")             private String coverUrl;
    @Column(name = "repo_url")              private String repoUrl;
    @Column(name = "demo_url")              private String demoUrl;
    @Column(name = "community_id")          private UUID communityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default private ProjectStatus status = ProjectStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "project_type", nullable = false, length = 20)
    @Builder.Default private ProjectType projectType = ProjectType.PERSONAL;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "project_tags", joinColumns = @JoinColumn(name = "project_id"))
    @Column(name = "tag") @Builder.Default private Set<String> tags = new HashSet<>();

    @Column(name = "max_contributors") private Integer maxContributors;
    @Column(name = "contributor_count", nullable = false) @Builder.Default private Long contributorCount = 0L;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum ProjectStatus { ACTIVE, COMPLETED, ARCHIVED, SEEKING_CONTRIBUTORS }
    public enum ProjectType   { PERSONAL, RESEARCH, HACKATHON, GRADUATION, OPEN_SOURCE }
}

