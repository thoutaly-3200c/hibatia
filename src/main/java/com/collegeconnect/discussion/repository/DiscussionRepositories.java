//package com.collegeconnect.discussion.repository;
//
//import com.collegeconnect.discussion.entity.Chatroom;
//import com.collegeconnect.discussion.entity.ChatroomMember;
//import com.collegeconnect.discussion.entity.LiveSession;
//import com.collegeconnect.discussion.entity.LiveSessionParticipant;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.Modifying;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.stereotype.Repository;
//
//import java.util.List;
//import java.util.Optional;
//import java.util.UUID;
//
//// ── Chatroom ──────────────────────────────────────────────────────────────────
//@Repository
//interface ChatroomRepository extends JpaRepository<Chatroom, UUID> {
//
//    Page<Chatroom> findByCommunityIdAndIsArchivedFalseOrderByLastMessageAtDesc(
//            UUID communityId, Pageable pageable);
//
//    List<Chatroom> findByContextTypeAndContextIdAndIsArchivedFalse(
//            Chatroom.ChatContext contextType, UUID contextId);
//
//    @Modifying
//    @Query("UPDATE Chatroom c SET c.memberCount = c.memberCount + :delta WHERE c.id = :id")
//    void updateMemberCount(UUID id, long delta);
//
//    @Modifying
//    @Query("UPDATE Chatroom c SET c.lastMessagePreview = :preview, c.lastMessageAt = CURRENT_TIMESTAMP WHERE c.id = :id")
//    void updateLastMessage(UUID id, String preview);
//}
//
//// ── ChatroomMember ────────────────────────────────────────────────────────────
//@Repository
//interface ChatroomMemberRepository extends JpaRepository<ChatroomMember, ChatroomMember.ChatroomMemberId> {
//
//    Optional<ChatroomMember> findByChatroomIdAndUserId(UUID chatroomId, UUID userId);
//
//    boolean existsByChatroomIdAndUserId(UUID chatroomId, UUID userId);
//
//    Page<ChatroomMember> findByChatroomId(UUID chatroomId, Pageable pageable);
//
//    /** All rooms a user is a member of, ordered by most recent message */
//    @Query("SELECT cm FROM ChatroomMember cm JOIN cm.chatroom c " +
//           "WHERE cm.user.id = :userId AND c.isArchived = false " +
//           "ORDER BY c.lastMessageAt DESC NULLS LAST")
//    Page<ChatroomMember> findUserRoomsOrdered(UUID userId, Pageable pageable);
//
//    boolean existsByChatroomIdAndUserIdAndRole(
//            UUID chatroomId, UUID userId, ChatroomMember.MemberRole role);
//}
//
//// ── LiveSession ───────────────────────────────────────────────────────────────
//@Repository
//interface LiveSessionRepository extends JpaRepository<LiveSession, UUID> {
//
//    Page<LiveSession> findByCommunityIdAndStatusOrderByScheduledAtAsc(
//            UUID communityId, LiveSession.SessionStatus status, Pageable pageable);
//
//    Page<LiveSession> findByContextTypeAndContextIdAndStatus(
//            Chatroom.ChatContext contextType, UUID contextId,
//            LiveSession.SessionStatus status, Pageable pageable);
//
//    Page<LiveSession> findByStatusOrderByScheduledAtAsc(
//            LiveSession.SessionStatus status, Pageable pageable);
//
//    @Modifying
//    @Query("UPDATE LiveSession ls SET ls.currentViewers = ls.currentViewers + :delta WHERE ls.id = :id")
//    void updateCurrentViewers(UUID id, int delta);
//
//    @Modifying
//    @Query("UPDATE LiveSession ls SET ls.peakViewers = :peak WHERE ls.id = :id AND ls.peakViewers < :peak")
//    void updatePeakViewers(UUID id, int peak);
//}
//
//// ── LiveSessionParticipant ────────────────────────────────────────────────────
//@Repository
//interface LiveSessionParticipantRepository extends JpaRepository<LiveSessionParticipant, UUID> {
//
//    Optional<LiveSessionParticipant> findBySessionIdAndUserId(UUID sessionId, UUID userId);
//
//    boolean existsBySessionIdAndUserId(UUID sessionId, UUID userId);
//
//    Page<LiveSessionParticipant> findBySessionIdAndLeftAtIsNull(UUID sessionId, Pageable pageable);
//
//    @Query("SELECT lsp FROM LiveSessionParticipant lsp " +
//           "WHERE lsp.session.id = :sessionId AND lsp.handRaised = true AND lsp.leftAt IS NULL " +
//           "ORDER BY lsp.joinedAt ASC")
//    List<LiveSessionParticipant> findRaisedHands(UUID sessionId);
//}
