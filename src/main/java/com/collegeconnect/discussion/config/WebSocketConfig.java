package com.collegeconnect.discussion.config;

import com.collegeconnect.discussion.handler.ChatWebSocketInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.*;

/**
 * WebSocket / STOMP configuration.
 *
 * Architecture:
 *  ┌─────────────┐    STOMP/WS     ┌──────────────────────────┐
 *  │   Browser   │ ◄─────────────► │  /ws  (SockJS endpoint)  │
 *  └─────────────┘                 └────────────┬─────────────┘
 *                                               │
 *                         ┌─────────────────────▼──────────────────────┐
 *                         │          Spring Message Broker              │
 *                         │                                             │
 *                         │  /app/*  → @MessageMapping handlers         │
 *                         │  /topic/* → subscribers (Redis-backed)      │
 *                         │  /user/*  → private per-user messages       │
 *                         └─────────────────────┬──────────────────────┘
 *                                               │
 *                                  ┌────────────▼────────────┐
 *                                  │  Redis Pub/Sub Channel   │
 *                                  │  (scales across nodes)   │
 *                                  └─────────────────────────┘
 *
 * Topics by feature:
 *   /topic/chat.{chatroomId}          — new messages
 *   /topic/chat.{chatroomId}.typing   — typing indicators
 *   /topic/chat.{chatroomId}.presence — join / leave events
 *   /topic/live.{sessionId}           — viewer count, status
 *   /topic/live.{sessionId}.hands     — hand-raise queue
 *   /user/{userId}/queue/dm           — direct messages / notifications
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final ChatWebSocketInterceptor wsInterceptor;

    @Value("${discussion.websocket.allowed-origins}")
    private String[] allowedOrigins;

    @Value("${spring.data.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    @Value("${spring.data.redis.password:}")
    private String redisPassword;

    // ── 1.  Register STOMP endpoint ──────────────────────────────────────────
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins)
                .withSockJS()                    // SockJS fallback for browsers without WS
                    .setHeartbeatTime(25_000);   // keep-alive every 25 s
    }

    // ── 2.  Configure broker ─────────────────────────────────────────────────
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Prefix for messages routed to @MessageMapping handlers
        registry.setApplicationDestinationPrefixes("/app");

        // Prefix for per-user private queues
        registry.setUserDestinationPrefix("/user");

        /*
         * Simple in-memory broker for /topic and /queue.
         *
         * For multi-node production, replace with Redis relay:
         *
         *   registry.enableStompBrokerRelay("/topic", "/queue")
         *       .setRelayHost(redisHost)    ← point to STOMP-compatible broker
         *       .setRelayPort(61613)        ← RabbitMQ STOMP plugin port
         *       .setClientLogin("...")
         *       .setClientPasscode("...");
         *
         * We use Redis pub/sub manually (RedisPubSubService) to achieve
         * the same cross-node fanout without requiring RabbitMQ.
         */
        registry.enableSimpleBroker("/topic", "/queue")
                .setHeartbeatValue(new long[]{10_000, 10_000})
                .setTaskScheduler(messageBrokerTaskScheduler());
    }

    @Bean(name = "customMessageBrokerTaskScheduler")
    public ThreadPoolTaskScheduler messageBrokerTaskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("ws-broker-");
        scheduler.initialize();
        return scheduler;
    }

    // ── 3.  Plug JWT authentication interceptor ──────────────────────────────
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(wsInterceptor);
    }

    // ── 4.  Tune channel thread pools ────────────────────────────────────────
    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        registration
                .setMessageSizeLimit(128 * 1024)      // 128 KB max message
                .setSendBufferSizeLimit(512 * 1024)   // 512 KB send buffer
                .setSendTimeLimit(20_000);             // 20 s send timeout
    }
}
