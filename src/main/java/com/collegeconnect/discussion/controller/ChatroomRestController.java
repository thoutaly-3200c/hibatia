package com.collegeconnect.discussion.controller;

import com.collegeconnect.discussion.dto.CreateChatroomRequest;
import com.collegeconnect.discussion.entity.*;
import com.collegeconnect.discussion.service.*;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid;
import lombok.*;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for chatroom management and message history.
 *
 * Base path: /api/v1/chatrooms
 *
 * Real-time messaging goes through WebSocket (/ws).
 * These REST endpoints handle:
 *   - Room CRUD
 *   - Member management
 *   - Message history (pagination)
 *   - Search
 *   - Presence (online users)
 */
@RestController
@RequestMapping("/chatrooms")
@RequiredArgsConstructor
public class


ChatroomRestController {

    private final ChatroomService    chatroomService;
    private final ChatMessageService messageService;
    private final PresenceService    presenceService;

    // ── Room management ───────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<Chatroom> create(
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody CreateChatroomRequest req) {
        UUID uid = uid(me);
        Chatroom room = chatroomService.create(
                uid, req.getName(), req.getDescription(),
                req.getCommunityId(), req.getContextType(),
                req.getContextId(), req.getRoomType());
        return ResponseEntity.status(HttpStatus.CREATED).body(room);
    }

    @PostMapping("/direct")
    public ResponseEntity<Chatroom> createDirect(
            @AuthenticationPrincipal UserDetails me,
            @RequestParam UUID targetUserId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatroomService.createDirect(uid(me), targetUserId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Chatroom> get(@PathVariable UUID id) {
        return ResponseEntity.ok(chatroomService.getById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Chatroom> update(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestBody UpdateRoomRequest req) {
        return ResponseEntity.ok(
                chatroomService.update(id, uid(me), req.getName(), req.getDescription()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> archive(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        chatroomService.archive(id, uid(me));
        return ResponseEntity.ok(new MessageResponse("Chatroom archived"));
    }

    @GetMapping("/my")
    public ResponseEntity<Page<ChatroomMember>> myRooms(
            @AuthenticationPrincipal UserDetails me,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(chatroomService.getUserRooms(uid(me), page, size));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<Page<Chatroom>> byCommunity(
            @PathVariable UUID communityId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(chatroomService.getCommunityRooms(communityId, page, size));
    }

    @GetMapping("/context/{type}/{contextId}")
    public ResponseEntity<List<Chatroom>> byContext(
            @PathVariable Chatroom.ChatContext type,
            @PathVariable UUID contextId) {
        return ResponseEntity.ok(chatroomService.getContextRooms(type, contextId));
    }

    // ── Membership ────────────────────────────────────────────────────────────

    @PostMapping("/{id}/join")
    public ResponseEntity<MessageResponse> join(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        chatroomService.join(id, uid(me));
        return ResponseEntity.ok(new MessageResponse("Joined chatroom"));
    }

    @DeleteMapping("/{id}/leave")
    public ResponseEntity<MessageResponse> leave(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        chatroomService.leave(id, uid(me));
        return ResponseEntity.ok(new MessageResponse("Left chatroom"));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<Page<ChatroomMember>> members(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(chatroomService.getMembers(id, page, size));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<MessageResponse> kick(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @PathVariable UUID userId) {
        // kick delegate needs to be added to service — delegating to leave for simplicity
        chatroomService.leave(id, userId);
        return ResponseEntity.ok(new MessageResponse("Member removed"));
    }

    @PatchMapping("/{id}/members/{userId}/role")
    public ResponseEntity<MessageResponse> changeRole(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @RequestParam ChatroomMember.MemberRole role) {
        chatroomService.changeRole(id, uid(me), userId, role);
        return ResponseEntity.ok(new MessageResponse("Role updated"));
    }

    @PatchMapping("/{id}/mute")
    public ResponseEntity<MessageResponse> mute(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestParam boolean muted) {
        chatroomService.setMuted(id, uid(me), muted);
        return ResponseEntity.ok(new MessageResponse(muted ? "Room muted" : "Room unmuted"));
    }

    // ── Message history ───────────────────────────────────────────────────────

    /**
     * GET /chatrooms/{id}/messages
     *
     * Query params:
     *   before  — ISO-8601 timestamp cursor (for infinite scroll)
     *   limit   — messages per page (max 100, default 50)
     *
     * First load:   omit `before`
     * Scroll up:    pass `before` = sentAt of oldest message in current view
     */
    @GetMapping("/{id}/messages")
    public ResponseEntity<List<ChatMessage>> history(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant before,
            @RequestParam(defaultValue = "50") int limit) {
        UUID uid = uid(me);
        List<ChatMessage> messages = before == null
                ? messageService.getHistory(id, uid, limit)
                : messageService.getHistoryBefore(id, uid, before, limit);
        return ResponseEntity.ok(messages);
    }

    @GetMapping("/{id}/messages/unread")
    public ResponseEntity<Map<String, Long>> unreadCount(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(Map.of("unread",
                messageService.getUnreadCount(id, uid(me))));
    }

    @GetMapping("/{id}/messages/search")
    public ResponseEntity<List<ChatMessage>> searchMessages(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestParam String q,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(messageService.search(id, uid(me), q, page, size));
    }

    @PatchMapping("/{id}/messages/read")
    public ResponseEntity<MessageResponse> markRead(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        chatroomService.markRead(id, uid(me));
        return ResponseEntity.ok(new MessageResponse("Marked as read"));
    }

    // ── Presence ──────────────────────────────────────────────────────────────

    @GetMapping("/{id}/online")
    public ResponseEntity<Map<String, Object>> onlineUsers(@PathVariable UUID id) {
        return ResponseEntity.ok(Map.of(
                "chatroomId", id,
                "onlineCount", presenceService.getOnlineCount(id),
                "onlineUsers", presenceService.getOnlineUsers(id)
        ));
    }

    // ── Inner DTOs ────────────────────────────────────────────────────────────
    @Data static class UpdateRoomRequest {
        private String name;
        private String description;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private UUID uid(UserDetails me) {
        return UUID.fromString(me.getUsername());
    }
}
