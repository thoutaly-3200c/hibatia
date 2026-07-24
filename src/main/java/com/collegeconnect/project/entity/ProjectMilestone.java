package com.collegeconnect.project.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  ProjectMilestone
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "project_milestones", indexes = {
    @Index(name = "idx_milestone_project", columnList = "project_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProjectMilestone {

    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;

    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "project_id", nullable = false) private Project project;

    @Column(nullable = false, length = 200) private String title;
    @Column(columnDefinition = "TEXT")      private String description;
    @Column(name = "due_date")              private Instant dueDate;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    @Builder.Default private MilestoneStatus status = MilestoneStatus.PENDING;

    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "order_index",  nullable = false) @Builder.Default private Integer orderIndex = 0;

    @CreatedDate @Column(name = "created_at", updatable = false, nullable = false) private Instant createdAt;
    @LastModifiedDate @Column(name = "updated_at", nullable = false)               private Instant updatedAt;

    public enum MilestoneStatus { PENDING, IN_PROGRESS, COMPLETED, CANCELLED }
}
