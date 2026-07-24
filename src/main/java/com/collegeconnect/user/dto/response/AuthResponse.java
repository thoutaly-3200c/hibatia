package com.collegeconnect.user.dto.response;
import lombok.*; import java.util.UUID;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuthResponse {
    private String accessToken;
    private String tokenType;
    private UserSummaryResponse user;
}
