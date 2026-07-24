package com.collegeconnect.discussion.repository;
import com.collegeconnect.discussion.entity.ChatroomMember;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.Optional; import java.util.UUID;

@Repository
public interface ChatroomMemberRepository extends JpaRepository<ChatroomMember, ChatroomMember.ChatroomMemberId> {
    Optional<ChatroomMember> findByChatroomIdAndUserId(UUID chatroomId, UUID userId);
    boolean existsByChatroomIdAndUserId(UUID chatroomId, UUID userId);
    Page<ChatroomMember> findByChatroomId(UUID chatroomId, Pageable p);
    @Query("SELECT cm FROM ChatroomMember cm JOIN cm.chatroom c WHERE cm.user.id = :userId AND c.isArchived = false ORDER BY c.lastMessageAt DESC NULLS LAST")
    Page<ChatroomMember> findUserRoomsOrdered(UUID userId, Pageable p);
    boolean existsByChatroomIdAndUserIdAndRole(UUID chatroomId, UUID userId, ChatroomMember.MemberRole role);
}
