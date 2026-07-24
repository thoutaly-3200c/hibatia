package com.collegeconnect.discussion.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "discussion.live-session")
public class AgoraProperties {

    private String agoraAppId;
    private String agoraAppCertificate;
    private int streamTokenExpirySeconds = 3600;
}
