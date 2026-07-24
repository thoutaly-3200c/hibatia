package com.collegeconnect.discussion.repository;
import com.collegeconnect.discussion.entity.Chatroom;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.List; import java.util.UUID;

@Repository
public interface ChatroomRepository extends JpaRepository<Chatroom, UUID> {
    Page<Chatroom> findByCommunityIdAndIsArchivedFalseOrderByLastMessageAtDesc(UUID communityId, Pageable p);
    List<Chatroom> findByContextTypeAndContextIdAndIsArchivedFalse(Chatroom.ChatContext type, UUID contextId);
    @Modifying @Query("UPDATE Chatroom c SET c.memberCount = c.memberCount + :delta WHERE c.id = :id")
    void updateMemberCount(UUID id, long delta);
    @Modifying @Query("UPDATE Chatroom c SET c.lastMessagePreview = :preview, c.lastMessageAt = CURRENT_TIMESTAMP WHERE c.id = :id")
    void updateLastMessage(UUID id, String preview);
}
