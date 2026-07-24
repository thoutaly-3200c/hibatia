package com.collegeconnect.discussion.service;

import com.collegeconnect.discussion.config.AgoraProperties;
import io.agora.media.RtcTokenBuilder2;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AgoraTokenService {

    private final AgoraProperties properties;

    public String buildToken(String channel, String userAccount, RtcTokenBuilder2.Role role) {
        if (properties.getAgoraAppId() == null || properties.getAgoraAppId().isBlank()
                || properties.getAgoraAppCertificate() == null || properties.getAgoraAppCertificate().isBlank()) {
            throw new IllegalStateException("Agora credentials are not configured");
        }

        int expiry = properties.getStreamTokenExpirySeconds();
        RtcTokenBuilder2 builder = new RtcTokenBuilder2();
        return builder.buildTokenWithUserAccount(
                properties.getAgoraAppId(),
                properties.getAgoraAppCertificate(),
                channel,
                userAccount,
                role,
                expiry,
                expiry
        );
    }
}
