package com.collegeconnect.discussion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.socket.EnableWebSocketSecurity;
import org.springframework.security.messaging.access.intercept.MessageMatcherDelegatingAuthorizationManager;

/**
 * WebSocket-level Spring Security.
 *
 * Requires the JWT interceptor (ChatWebSocketInterceptor) to have already
 * set the Authentication on the CONNECT frame.
 *
 * Rules:
 *  - CONNECT / DISCONNECT / HEARTBEAT → permit all (auth checked in interceptor)
 *  - SUBSCRIBE to /topic/** → must be authenticated
 *  - SEND to /app/**       → must be authenticated
 *  - Everything else       → deny
 */
@Configuration
@EnableWebSocketSecurity
public class WebSocketSecurityConfig {

    @Bean
    AuthorizationManager<Message<?>> messageAuthorizationManager(
            MessageMatcherDelegatingAuthorizationManager.Builder messages) {
        return messages
                // handshake frames — auth is enforced in the STOMP interceptor
                .simpTypeMatchers(
                        SimpMessageType.CONNECT,
                        SimpMessageType.DISCONNECT,
                        SimpMessageType.HEARTBEAT)
                .permitAll()
                // subscriptions require a valid user
                .simpSubscribeDestMatchers("/topic/**", "/queue/**", "/user/**")
                .authenticated()
                // application sends require a valid user
                .simpDestMatchers("/app/**")
                .authenticated()
                .anyMessage()
                .denyAll()
                .build();
    }
}
