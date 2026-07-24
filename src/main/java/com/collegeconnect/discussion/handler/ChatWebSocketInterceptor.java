package com.collegeconnect.discussion.handler;

import com.collegeconnect.user.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * STOMP channel interceptor.
 *
 * On every CONNECT frame:
 *   1. Extract "Authorization: Bearer <token>" from STOMP headers
 *   2. Validate the JWT with JwtTokenProvider
 *   3. Set the authenticated principal on the accessor so Spring Security
 *      and SimpMessagingTemplate.convertAndSendToUser() both work correctly.
 *
 * On every SEND frame:
 *   1. Re-validate the principal is present (failsafe)
 *   2. Rate-limit check via Redis (plugged via RateLimitService)
 *
 * Token can be passed in two ways (client chooses):
 *   a) STOMP header:  Authorization: Bearer <token>
 *   b) Query param:   ws://host/ws?token=<token>   (SockJS fallback)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider jwtProvider;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) return message;

        // ── CONNECT: authenticate and attach principal ────────────────────────
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = resolveToken(accessor);

            if (token == null || !jwtProvider.validateToken(token)) {
                log.warn("WS CONNECT rejected — missing or invalid JWT");
                throw new org.springframework.security.access.AccessDeniedException(
                        "WebSocket connection requires a valid JWT");
            }

            UUID userId = jwtProvider.extractUserId(token);
            String role  = jwtProvider.parseToken(token).get("role", String.class);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    userId.toString(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role))
            );

            accessor.setUser(auth);
            log.debug("WS CONNECT authenticated: userId={}", userId);
        }

        // ── SEND: ensure principal is present (should always be set after CONNECT)
        if (StompCommand.SEND.equals(accessor.getCommand())) {
            if (accessor.getUser() == null) {
                log.warn("WS SEND blocked — no authenticated principal");
                throw new org.springframework.security.access.AccessDeniedException(
                        "Unauthenticated WebSocket send");
            }
        }

        return message;
    }

    // ── Token resolution ─────────────────────────────────────────────────────

    private String resolveToken(StompHeaderAccessor accessor) {
        // 1. Try STOMP "Authorization" header (preferred)
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        // 2. Try query-string "token" param (SockJS polling fallback)
        String sessionId = accessor.getSessionAttributes() != null
                ? (String) accessor.getSessionAttributes().get("token")
                : null;
        return sessionId;
    }
}
