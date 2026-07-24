package com.collegeconnect.discussion.entity;

import com.collegeconnect.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chatroom_members", indexes = {
    @Index(name = "idx_cm_room",   columnList = "chatroom_id"),
    @Index(name = "idx_cm_user",   columnList = "user_id")
})
@EntityListeners(AuditingEntityListener.class)
@IdClass(ChatroomMember.ChatroomMemberId.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ChatroomMember {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chatroom_id", nullable = false)
    private Chatroom chatroom;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MemberRole role = MemberRole.MEMBER;

    /** Track the last message this member read (for unread badge) */
    @Column(name = "last_read_at")
    private Instant lastReadAt;

    /** Soft-mute the room without leaving */
    @Column(name = "is_muted", nullable = false)
    @Builder.Default
    private Boolean isMuted = false;

    @CreatedDate
    @Column(name = "joined_at", updatable = false, nullable = false)
    private Instant joinedAt;

    public enum MemberRole { ADMIN, MODERATOR, MEMBER }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ChatroomMemberId implements Serializable {
        private UUID chatroom;
        private UUID user;
    }
}
