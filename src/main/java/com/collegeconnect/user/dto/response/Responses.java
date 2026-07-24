//package com.collegeconnect.user.dto.response;
//
//import com.collegeconnect.user.entity.User;
//import com.collegeconnect.user.entity.UserVerification;
//import lombok.*;
//
//import java.time.Instant;
//import java.util.Set;
//import java.util.UUID;
//
//// ─── Auth Responses ───────────────────────────────────────
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//public class AuthResponse {
//    private String accessToken;
//    private String tokenType = "Bearer";
//    private UserSummaryResponse user;
//}
//
//// ─── User Profile Responses ───────────────────────────────
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//class UserProfileResponse {
//    private UUID id;
//    private String username;
//    private String fullName;
//    private String bio;
//    private String avatarUrl;
//    private String coverUrl;
//    private String university;
//    private String department;
//    private Set<String> skills;
//    private String githubUrl;
//    private String linkedinUrl;
//    private String websiteUrl;
//    private User.Role role;
//    private User.VerificationLevel verificationLevel;
//    private int reputationScore;
//    private long followersCount;
//    private long followingCount;
//    private Instant createdAt;
//    // Only in /profile/me
//    private String email;
//    private Boolean isEmailVerified;
//}
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//class UserSummaryResponse {
//    private UUID id;
//    private String username;
//    private String fullName;
//    private String avatarUrl;
//    private User.Role role;
//    private User.VerificationLevel verificationLevel;
//    private int reputationScore;
//}
//
//// ─── Verification Responses ───────────────────────────────
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//class VerificationStatusResponse {
//    private UUID id;
//    private UserVerification.VerificationType verificationType;
//    private UserVerification.Status status;
//    private String rejectionReason;
//    private Instant submittedAt;
//    private Instant reviewedAt;
//}
//
//// ─── Follow Responses ─────────────────────────────────────
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//class FollowStatusResponse {
//    private boolean isFollowing;
//    private long followersCount;
//    private long followingCount;
//}
//
//// ─── Generic ──────────────────────────────────────────────
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//class MessageResponse {
//    private String message;
//}
//
//@Data @Builder @NoArgsConstructor @AllArgsConstructor
//class PageResponse<T> {
//    private java.util.List<T> content;
//    private int page;
//    private int size;
//    private long totalElements;
//    private int totalPages;
//    private boolean last;
//}
