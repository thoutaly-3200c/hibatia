package com.collegeconnect.discussion.service;

import com.collegeconnect.discussion.dto.WsPayloads;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Tracks which users are online in each chatroom using Redis Sets.
 *
 * Redis key patterns:
 *   presence:room:{chatroomId}     → Set<userId>        TTL: 30 min (refreshed on heartbeat)
 *   presence:user:{userId}:rooms   → Set<chatroomId>    TTL: 30 min
 *
 * When a user sends a STOMP DISCONNECT or goes offline (TTL expiry),
 * their entry is removed and a PRESENCE event is broadcast.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PresenceService {

    private static final String ROOM_PREFIX      = "presence:room:";
    private static final String USER_ROOMS_PREFIX = "presence:user:";
    private static final Duration TTL            = Duration.ofMinutes(30);

    private final StringRedisTemplate  redisTemplate;
    private final RedisPubSubService   pubSub;

    // ── User joined room ──────────────────────────────────────────────────────
    public void userJoined(UUID chatroomId, UUID userId, String username, String avatarUrl) {
        String roomKey = roomKey(chatroomId);
        String userKey = userKey(userId);

        redisTemplate.opsForSet().add(roomKey, userId.toString());
        redisTemplate.expire(roomKey, TTL);
        redisTemplate.opsForSet().add(userKey, chatroomId.toString());
        redisTemplate.expire(userKey, TTL);

        pubSub.publishPresence(chatroomId, WsPayloads.PresenceEvent.builder()
                .chatroomId(chatroomId)
                .userId(userId)
                .username(username)
                .avatarUrl(avatarUrl)
                .action("JOINED")
                .timestamp(Instant.now())
                .build());

        log.debug("User {} joined room {}", userId, chatroomId);
    }

    // ── User left room ────────────────────────────────────────────────────────
    public void userLeft(UUID chatroomId, UUID userId, String username) {
        redisTemplate.opsForSet().remove(roomKey(chatroomId), userId.toString());
        redisTemplate.opsForSet().remove(userKey(userId), chatroomId.toString());

        pubSub.publishPresence(chatroomId, WsPayloads.PresenceEvent.builder()
                .chatroomId(chatroomId)
                .userId(userId)
                .username(username)
                .action("LEFT")
                .timestamp(Instant.now())
                .build());

        log.debug("User {} left room {}", userId, chatroomId);
    }

    // ── Heartbeat: refresh TTL ────────────────────────────────────────────────
    public void heartbeat(UUID userId, UUID chatroomId) {
        redisTemplate.expire(roomKey(chatroomId), TTL);
        redisTemplate.expire(userKey(userId), TTL);
    }

    // ── Queries ───────────────────────────────────────────────────────────────
    public Set<UUID> getOnlineUsers(UUID chatroomId) {
        Set<String> members = redisTemplate.opsForSet().members(roomKey(chatroomId));
        if (members == null) return Set.of();
        return members.stream().map(UUID::fromString).collect(Collectors.toSet());
    }

    public long getOnlineCount(UUID chatroomId) {
        Long size = redisTemplate.opsForSet().size(roomKey(chatroomId));
        return size != null ? size : 0L;
    }

    public boolean isOnline(UUID userId, UUID chatroomId) {
        return Boolean.TRUE.equals(
                redisTemplate.opsForSet().isMember(roomKey(chatroomId), userId.toString()));
    }

    public Set<UUID> getUserRooms(UUID userId) {
        Set<String> rooms = redisTemplate.opsForSet().members(userKey(userId));
        if (rooms == null) return Set.of();
        return rooms.stream().map(UUID::fromString).collect(Collectors.toSet());
    }

    // ── Key builders ──────────────────────────────────────────────────────────
    private String roomKey(UUID chatroomId)  { return ROOM_PREFIX      + chatroomId; }
    private String userKey(UUID userId)      { return USER_ROOMS_PREFIX + userId + ":rooms"; }
}
