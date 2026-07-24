package com.collegeconnect.discussion.handler;

import com.collegeconnect.discussion.service.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.*;

import java.util.UUID;

/**
 * Listens for Spring WebSocket lifecycle events to maintain presence state.
 *
 * Events handled:
 *   SessionConnectedEvent   → user WebSocket session established
 *   SessionDisconnectEvent  → user WebSocket session closed (tab close, network drop, etc.)
 *   SessionSubscribeEvent   → user subscribed to a specific room topic
 *   SessionUnsubscribeEvent → user unsubscribed from a topic
 *
 * When a user disconnects we clean up their presence in all rooms
 * they were in, broadcast LEAVE events, and remove Redis keys.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {

    private final PresenceService presenceService;

    // ── Connected ─────────────────────────────────────────────────────────────
    @EventListener
    public void handleConnect(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        log.debug("WS session connected: {}", sessionId);
    }

    // ── Disconnected ──────────────────────────────────────────────────────────
    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();

        // Retrieve userId stored in the session attributes during CONNECT
        if (accessor.getUser() == null) {
            log.debug("WS disconnect — no principal, session={}", sessionId);
            return;
        }

        UUID userId = UUID.fromString(accessor.getUser().getName());
        String username = (String) accessor.getSessionAttributes()
                .getOrDefault("username", userId.toString());

        log.debug("WS session disconnected: userId={}, session={}", userId, sessionId);

        // Clean up presence for all rooms this user was in
        presenceService.getUserRooms(userId).forEach(chatroomId -> {
            try {
                presenceService.userLeft(chatroomId, userId, username);
            } catch (Exception e) {
                log.warn("Failed to clean up presence for user {} in room {}: {}",
                        userId, chatroomId, e.getMessage());
            }
        });
    }

    // ── Subscribe ─────────────────────────────────────────────────────────────
    @EventListener
    public void handleSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = accessor.getDestination();
        log.debug("WS subscribe: {} → {}", accessor.getSessionId(), destination);
    }

    // ── Unsubscribe ───────────────────────────────────────────────────────────
    @EventListener
    public void handleUnsubscribe(SessionUnsubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = accessor.getDestination();
        log.debug("WS unsubscribe: {} from {}", accessor.getSessionId(), destination);

        if (destination == null || accessor.getUser() == null) return;

        // If unsubscribing from a chat room topic, publish presence LEAVE
        if (destination.startsWith("/topic/chat.") && !destination.contains(".typing")
                && !destination.contains(".presence")) {
            try {
                String roomIdStr = destination.substring("/topic/chat.".length());
                UUID chatroomId  = UUID.fromString(roomIdStr);
                UUID userId      = UUID.fromString(accessor.getUser().getName());
                String username  = (String) accessor.getSessionAttributes()
                        .getOrDefault("username", userId.toString());

                presenceService.userLeft(chatroomId, userId, username);
            } catch (Exception e) {
                log.debug("Could not parse room ID from unsubscribe destination: {}", destination);
            }
        }
    }
}
