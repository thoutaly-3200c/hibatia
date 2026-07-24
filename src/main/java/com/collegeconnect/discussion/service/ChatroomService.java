package com.collegeconnect.discussion.service;

import com.collegeconnect.discussion.entity.*;
import com.collegeconnect.discussion.repository.*;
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
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatroomService {

    private final ChatroomRepository       chatroomRepo;
    private final ChatroomMemberRepository memberRepo;
    private final UserRepository           userRepo;
    private final PresenceService          presenceService;

    // ── Create room ───────────────────────────────────────────────────────────
    @Transactional
    public Chatroom create(UUID creatorId, String name, String description,
                           UUID communityId, Chatroom.ChatContext contextType,
                           UUID contextId, Chatroom.RoomType roomType) {
        User creator = findUser(creatorId);

        Chatroom room = Chatroom.builder()
                .name(name)
                .description(description)
                .communityId(communityId)
                .contextType(contextType != null ? contextType : Chatroom.ChatContext.GENERAL)
                .contextId(contextId)
                .roomType(roomType != null ? roomType : Chatroom.RoomType.GROUP)
                .createdBy(creator)
                .memberCount(1L)
                .build();
        chatroomRepo.save(room);

        // Creator auto-joins as ADMIN
        memberRepo.save(ChatroomMember.builder()
                .chatroom(room)
                .user(creator)
                .role(ChatroomMember.MemberRole.ADMIN)
                .joinedAt(Instant.now())
                .build());

        log.info("Chatroom created: {} [{}] by {}", name, room.getId(), creatorId);
        return room;
    }

    // ── Create DM room between two users ─────────────────────────────────────
    @Transactional
    public Chatroom createDirect(UUID userAId, UUID userBId) {
        User userA = findUser(userAId);
        User userB = findUser(userBId);

        Chatroom room = Chatroom.builder()
                .name("DM")
                .contextType(Chatroom.ChatContext.GENERAL)
                .roomType(Chatroom.RoomType.DIRECT)
                .createdBy(userA)
                .memberCount(2L)
                .build();
        chatroomRepo.save(room);

        memberRepo.save(ChatroomMember.builder()
                .chatroom(room).user(userA).role(ChatroomMember.MemberRole.MEMBER)
                .joinedAt(Instant.now()).build());
        memberRepo.save(ChatroomMember.builder()
                .chatroom(room).user(userB).role(ChatroomMember.MemberRole.MEMBER)
                .joinedAt(Instant.now()).build());

        return room;
    }

    // ── Update ────────────────────────────────────────────────────────────────
    @Transactional
    public Chatroom update(UUID roomId, UUID userId, String name, String description) {
        Chatroom room = findRoom(roomId);
        requireAdminOrMod(roomId, userId);
        if (name        != null) room.setName(name);
        if (description != null) room.setDescription(description);
        return chatroomRepo.save(room);
    }

    // ── Archive ───────────────────────────────────────────────────────────────
    @Transactional
    public void archive(UUID roomId, UUID userId) {
        Chatroom room = findRoom(roomId);
        requireAdmin(roomId, userId);
        room.setIsArchived(true);
        chatroomRepo.save(room);
    }

    // ── Join ──────────────────────────────────────────────────────────────────
    @Transactional
    public void join(UUID roomId, UUID userId) {
        Chatroom room = findRoom(roomId);
        if (memberRepo.existsByChatroomIdAndUserId(roomId, userId))
            throw new ConflictException("Already a member of this chatroom");
        User user = findUser(userId);
        memberRepo.save(ChatroomMember.builder()
                .chatroom(room).user(user).role(ChatroomMember.MemberRole.MEMBER)
                .joinedAt(Instant.now()).build());
        chatroomRepo.updateMemberCount(roomId, 1);
    }

    // ── Leave ─────────────────────────────────────────────────────────────────
    @Transactional
    public void leave(UUID roomId, UUID userId) {
        ChatroomMember member = memberRepo.findByChatroomIdAndUserId(roomId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Not a member"));
        if (member.getRole() == ChatroomMember.MemberRole.ADMIN)
            throw new BadRequestException("Admin must transfer role before leaving");
        memberRepo.delete(member);
        chatroomRepo.updateMemberCount(roomId, -1);
    }

    // ── Kick member ───────────────────────────────────────────────────────────
    @Transactional
    public void kick(UUID roomId, UUID modId, UUID targetId) {
        requireAdminOrMod(roomId, modId);
        ChatroomMember target = memberRepo.findByChatroomIdAndUserId(roomId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        memberRepo.delete(target);
        chatroomRepo.updateMemberCount(roomId, -1);
    }

    // ── Change role ───────────────────────────────────────────────────────────
    @Transactional
    public void changeRole(UUID roomId, UUID adminId, UUID targetId, ChatroomMember.MemberRole role) {
        requireAdmin(roomId, adminId);
        ChatroomMember target = memberRepo.findByChatroomIdAndUserId(roomId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        target.setRole(role);
        memberRepo.save(target);
    }

    // ── Mute / unmute ─────────────────────────────────────────────────────────
    @Transactional
    public void setMuted(UUID roomId, UUID userId, boolean muted) {
        ChatroomMember member = memberRepo.findByChatroomIdAndUserId(roomId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Not a member"));
        member.setIsMuted(muted);
        memberRepo.save(member);
    }

    // ── Update last-read ──────────────────────────────────────────────────────
    @Transactional
    public void markRead(UUID roomId, UUID userId) {
        memberRepo.findByChatroomIdAndUserId(roomId, userId).ifPresent(m -> {
            m.setLastReadAt(Instant.now());
            memberRepo.save(m);
        });
    }

    // ── Queries ───────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Chatroom getById(UUID roomId) { return findRoom(roomId); }

    @Transactional(readOnly = true)
    public Page<ChatroomMember> getUserRooms(UUID userId, int page, int size) {
        return memberRepo.findUserRoomsOrdered(userId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Chatroom> getCommunityRooms(UUID communityId, int page, int size) {
        return chatroomRepo.findByCommunityIdAndIsArchivedFalseOrderByLastMessageAtDesc(
                communityId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public List<Chatroom> getContextRooms(Chatroom.ChatContext type, UUID contextId) {
        return chatroomRepo.findByContextTypeAndContextIdAndIsArchivedFalse(type, contextId);
    }

    @Transactional(readOnly = true)
    public Page<ChatroomMember> getMembers(UUID roomId, int page, int size) {
        return memberRepo.findByChatroomId(roomId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public boolean isMember(UUID roomId, UUID userId) {
        return memberRepo.existsByChatroomIdAndUserId(roomId, userId);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private Chatroom findRoom(UUID id) {
        return chatroomRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chatroom not found"));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void requireAdmin(UUID roomId, UUID userId) {
        if (!memberRepo.existsByChatroomIdAndUserIdAndRole(roomId, userId, ChatroomMember.MemberRole.ADMIN))
            throw new ForbiddenException("Only chatroom admin can perform this action");
    }

    private void requireAdminOrMod(UUID roomId, UUID userId) {
        boolean admin = memberRepo.existsByChatroomIdAndUserIdAndRole(roomId, userId, ChatroomMember.MemberRole.ADMIN);
        boolean mod   = memberRepo.existsByChatroomIdAndUserIdAndRole(roomId, userId, ChatroomMember.MemberRole.MODERATOR);
        if (!admin && !mod) throw new ForbiddenException("Insufficient chatroom permissions");
    }
}
