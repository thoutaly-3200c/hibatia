package com.collegeconnect.community.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "community_members")
@EntityListeners(AuditingEntityListener.class)
@IdClass(CommunityMember.CommunityMemberId.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CommunityMember {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "community_id", nullable = false)
    private Community community;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MemberRole role = MemberRole.MEMBER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MemberStatus status = MemberStatus.ACTIVE;

    @CreatedDate @Column(name = "joined_at", updatable = false, nullable = false)
    private Instant joinedAt;

    public enum MemberRole  { ADMIN, MODERATOR, MEMBER }
    public enum MemberStatus { ACTIVE, BANNED, PENDING }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class CommunityMemberId implements Serializable {
        private UUID community;
        private UUID user;
    }
}
