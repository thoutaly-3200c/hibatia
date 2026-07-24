package com.collegeconnect.project.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  ProjectContributor
// ─────────────────────────────────────────────────────────────────────────────
@Entity @Table(name = "project_contributors")
@EntityListeners(AuditingEntityListener.class)
@IdClass(ProjectContributor.ContributorId.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProjectContributor {

    @Id @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "project_id", nullable = false) private Project project;
    @Id @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id",    nullable = false) private User user;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    @Builder.Default private ContributorRole role = ContributorRole.CONTRIBUTOR;

    @Column(length = 100) private String contribution; // e.g. "Backend developer"
    @CreatedDate @Column(name = "joined_at", updatable = false, nullable = false) private Instant joinedAt;

    public enum ContributorRole { OWNER, CO_OWNER, CONTRIBUTOR, REVIEWER }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ContributorId implements Serializable {
        private UUID project;
        private UUID user;
    }
}
