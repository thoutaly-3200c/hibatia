package com.collegeconnect.discussion.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.UUID;

/**
 * Redis Pub/Sub service for real-time cross-node message fanout.
 *
 * Flow:
 *   Node A writes message → publishes to Redis channel "chat:{roomId}"
 *   Node B (or A itself) receives it → broadcasts via SimpMessagingTemplate
 *
 * This allows horizontal scaling: multiple app instances all receive
 * every message and push it to their locally-connected WebSocket clients.
 *
 * Redis channel naming:
 *   chat:{chatroomId}           — chat messages
 *   chat:{chatroomId}:typing    — typing indicators
 *   chat:{chatroomId}:presence  — join/leave events
 *   live:{sessionId}            — live session events
 *   live:{sessionId}:hands      — hand-raise events
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisPubSubService {

    private static final String CHAT_CHANNEL_PREFIX     = "chat:";
    private static final String TYPING_SUFFIX           = ":typing";
    private static final String PRESENCE_SUFFIX         = ":presence";
    private static final String LIVE_CHANNEL_PREFIX     = "live:";
    private static final String HANDS_SUFFIX            = ":hands";

    private final StringRedisTemplate          redisTemplate;
    private final SimpMessagingTemplate        brokerTemplate;
    private final RedisConnectionFactory       connectionFactory;
    private final ObjectMapper                 objectMapper;
    private RedisMessageListenerContainer      listenerContainer;

    // ── Setup listener container ──────────────────────────────────────────────
    @PostConstruct
    public void init() {
        listenerContainer = new RedisMessageListenerContainer();
        listenerContainer.setConnectionFactory(connectionFactory);
        // Required when constructing manually; ensures subscriber infrastructure is created.
        listenerContainer.afterPropertiesSet();

        // Subscribe to all chat and live channels with wildcards
        MessageListenerAdapter chatAdapter = new MessageListenerAdapter(this, "onRedisMessage");
        listenerContainer.addMessageListener(chatAdapter, new PatternTopic(CHAT_CHANNEL_PREFIX + "*"));
        listenerContainer.addMessageListener(chatAdapter, new PatternTopic(LIVE_CHANNEL_PREFIX + "*"));

        listenerContainer.start();
        log.info("Redis pub/sub listener started — subscribed to chat:* and live:*");
    }

    // ── Publish helpers ───────────────────────────────────────────────────────

    public void publishChatMessage(UUID chatroomId, Object payload) {
        publish(CHAT_CHANNEL_PREFIX + chatroomId, payload);
    }

    public void publishTyping(UUID chatroomId, Object payload) {
        publish(CHAT_CHANNEL_PREFIX + chatroomId + TYPING_SUFFIX, payload);
    }

    public void publishPresence(UUID chatroomId, Object payload) {
        publish(CHAT_CHANNEL_PREFIX + chatroomId + PRESENCE_SUFFIX, payload);
    }

    public void publishLiveEvent(UUID sessionId, Object payload) {
        publish(LIVE_CHANNEL_PREFIX + sessionId, payload);
    }

    public void publishHandRaise(UUID sessionId, Object payload) {
        publish(LIVE_CHANNEL_PREFIX + sessionId + HANDS_SUFFIX, payload);
    }

    // ── Inbound: Redis → WebSocket broadcast ─────────────────────────────────

    /**
     * Called by MessageListenerAdapter when a message arrives on any subscribed Redis channel.
     * Routes the message to the correct STOMP destination.
     */
    public void onRedisMessage(String message, String channel) {
        try {
            if (channel.startsWith(CHAT_CHANNEL_PREFIX)) {
                String rest = channel.substring(CHAT_CHANNEL_PREFIX.length());

                if (rest.endsWith(TYPING_SUFFIX)) {
                    String roomId = rest.substring(0, rest.length() - TYPING_SUFFIX.length());
                    brokerTemplate.convertAndSend("/topic/chat." + roomId + ".typing", message);

                } else if (rest.endsWith(PRESENCE_SUFFIX)) {
                    String roomId = rest.substring(0, rest.length() - PRESENCE_SUFFIX.length());
                    brokerTemplate.convertAndSend("/topic/chat." + roomId + ".presence", message);

                } else {
                    // plain chat message
                    brokerTemplate.convertAndSend("/topic/chat." + rest, message);
                }

            } else if (channel.startsWith(LIVE_CHANNEL_PREFIX)) {
                String rest = channel.substring(LIVE_CHANNEL_PREFIX.length());

                if (rest.endsWith(HANDS_SUFFIX)) {
                    String sessionId = rest.substring(0, rest.length() - HANDS_SUFFIX.length());
                    brokerTemplate.convertAndSend("/topic/live." + sessionId + ".hands", message);
                } else {
                    brokerTemplate.convertAndSend("/topic/live." + rest, message);
                }
            }
        } catch (Exception e) {
            log.error("Failed to route Redis message from channel {}: {}", channel, e.getMessage());
        }
    }

    // ── Core publish ──────────────────────────────────────────────────────────
    private void publish(String channel, Object payload) {
        try {
            String json = payload instanceof String
                    ? (String) payload
                    : objectMapper.writeValueAsString(payload);
            redisTemplate.convertAndSend(channel, json);
        } catch (Exception e) {
            log.error("Failed to publish to Redis channel {}: {}", channel, e.getMessage());
        }
    }
}
