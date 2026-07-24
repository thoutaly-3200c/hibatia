package com.collegeconnect.user.dto.response;
import com.collegeconnect.user.entity.User; import lombok.*; import java.time.Instant; import java.util.Set; import java.util.UUID;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UserProfileResponse {
    private UUID id; private String username; private String email;
    private String fullName; private String bio; private String avatarUrl; private String coverUrl;
    private String university; private String department; private Set<String> skills;
    private String githubUrl; private String linkedinUrl; private String websiteUrl;
    private User.Role role; private User.VerificationLevel verificationLevel;
    private int reputationScore; private long followersCount; private long followingCount;
    private Boolean isEmailVerified; private Instant createdAt;
}
