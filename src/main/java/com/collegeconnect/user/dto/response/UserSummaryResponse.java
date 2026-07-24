package com.collegeconnect.user.dto.response;
import com.collegeconnect.user.entity.User; import lombok.*; import java.util.UUID;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UserSummaryResponse {
    private UUID id; private String username; private String fullName;
    private String avatarUrl; private User.Role role;
    private User.VerificationLevel verificationLevel; private int reputationScore;
}
