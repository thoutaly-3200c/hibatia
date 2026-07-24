package com.collegeconnect.discussion.controller;

import com.collegeconnect.discussion.dto.WsPayloads;
import com.collegeconnect.discussion.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.*;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

/**
 * WebSocket STOMP message handlers.
 *
 * Client sends to  /app/<destination>
 * Server pushes to /topic/<destination>  (via Redis pub/sub)
 *
 * ┌─────────────────────────────────────────────────────────────────────────┐
 * │  STOMP Destination Map                                                  │
 * ├──────────────────────────────┬──────────────────────────────────────────┤
 * │  Client SENDS to             │  Server BROADCASTS to                   │
 * ├──────────────────────────────┼──────────────────────────────────────────┤
 * │  /app/chat.send              │  /topic/chat.{roomId}                   │
 * │  /app/chat.edit              │  /topic/chat.{roomId}     (EDIT event)  │
 * │  /app/chat.delete            │  /topic/chat.{roomId}     (DELETE event)│
 * │  /app/chat.react             │  /topic/chat.{roomId}     (REACT event) │
 * │  /app/chat.typing            │  /topic/chat.{roomId}.typing            │
 * │  /app/chat.read              │  (no broadcast — updates DB only)       │
 * │  /app/live.join              │  /topic/live.{sessionId}  (viewer count)│
 * │  /app/live.leave             │  /topic/live.{sessionId}  (viewer count)│
 * │  /app/live.hand              │  /topic/live.{sessionId}.hands          │
 * └──────────────────────────────┴──────────────────────────────────────────┘
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketController {

    private final ChatMessageService messageService;
    private final ChatroomService    chatroomService;
    private final LiveSessionService liveService;
    private final RedisPubSubService pubSub;
    private final PresenceService    presenceService;

    // ── Send message ──────────────────────────────────────────────────────────
    @MessageMapping("/chat.send")
    public void sendMessage(WsPayloads.SendMessagePayload payload, Principal principal) {
        UUID userId = extractUserId(principal);
        log.debug("WS send: user={} room={}", userId, payload.getChatroomId());
        messageService.send(payload, userId);
        // Redis fanout is triggered inside ChatMessageService.send()
    }

    // ── Edit message ──────────────────────────────────────────────────────────
    @MessageMapping("/chat.edit")
    public void editMessage(WsPayloads.EditMessagePayload payload, Principal principal) {
        UUID userId = extractUserId(principal);
        messageService.edit(payload.getMessageId(), userId, payload.getNewContent());
    }

    // ── Delete message ────────────────────────────────────────────────────────
    @MessageMapping("/chat.delete")
    public void deleteMessage(WsPayloads.DeleteMessagePayload payload, Principal principal) {
        UUID userId = extractUserId(principal);
        messageService.delete(payload.getMessageId(), userId);
    }

    // ── React to message ──────────────────────────────────────────────────────
    @MessageMapping("/chat.react")
    public void react(WsPayloads.ReactPayload payload, Principal principal) {
        UUID userId = extractUserId(principal);
        messageService.react(payload.getMessageId(), userId, payload.getEmoji());
    }

    // ── Typing indicator ──────────────────────────────────────────────────────
    @MessageMapping("/chat.typing")
    public void typing(WsPayloads.TypingPayload payload, Principal principal,
                       SimpMessageHeaderAccessor headerAccessor) {
        UUID userId = extractUserId(principal);
        // Resolve username from session attributes for lightweight event
        String username = (String) headerAccessor.getSessionAttributes()
                .getOrDefault("username", userId.toString());

        pubSub.publishTyping(payload.getChatroomId(), WsPayloads.TypingEvent.builder()
                .chatroomId(payload.getChatroomId())
                .userId(userId)
                .username(username)
                .isTyping(payload.isTyping())
                .build());
    }

    // ── Read receipt ──────────────────────────────────────────────────────────
    @MessageMapping("/chat.read")
    public void markRead(WsPayloads.ReadReceiptPayload payload, Principal principal) {
        UUID userId = extractUserId(principal);
        chatroomService.markRead(payload.getChatroomId(), userId);
    }

    // ── Join room (presence) ──────────────────────────────────────────────────
    @SubscribeMapping("/topic/chat.{roomId}")
    public void subscribeRoom(@DestinationVariable String roomId,
                               Principal principal,
                               SimpMessageHeaderAccessor headerAccessor) {
        UUID userId  = extractUserId(principal);
        UUID chatroomId = UUID.fromString(roomId);
        String username = (String) headerAccessor.getSessionAttributes()
                .getOrDefault("username", userId.toString());
        String avatar   = (String) headerAccessor.getSessionAttributes()
                .getOrDefault("avatarUrl", "");

        presenceService.userJoined(chatroomId, userId, username, avatar);
        log.debug("User {} subscribed to room {}", userId, roomId);
    }

    // ── Live session: join ────────────────────────────────────────────────────
    @MessageMapping("/live.join")
    public void joinLive(@Payload UUID sessionId, Principal principal) {
        UUID userId = extractUserId(principal);
        liveService.join(sessionId, userId);
    }

    // ── Live session: leave ───────────────────────────────────────────────────
    @MessageMapping("/live.leave")
    public void leaveLive(@Payload UUID sessionId, Principal principal) {
        UUID userId = extractUserId(principal);
        liveService.leave(sessionId, userId);
    }

    // ── Live session: hand raise ──────────────────────────────────────────────
    @MessageMapping("/live.hand")
    public void handRaise(WsPayloads.HandRaisePayload payload, Principal principal) {
        UUID userId = extractUserId(principal);
        liveService.setHandRaised(payload.getSessionId(), userId, payload.isRaised());
    }

    // ── Utility ───────────────────────────────────────────────────────────────
    private UUID extractUserId(Principal principal) {
        if (principal == null)
            throw new org.springframework.security.access.AccessDeniedException("Not authenticated");
        return UUID.fromString(principal.getName());
    }
}
