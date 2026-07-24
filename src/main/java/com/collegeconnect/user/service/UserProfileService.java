package com.collegeconnect.user.service;

import com.collegeconnect.user.dto.request.UpdateProfileRequest;
import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserProfileService {

    private final UserRepository       userRepository;
    private final UserFollowRepository followRepository;
    private final CloudinaryService    cloudinaryService;

    // ── Get Own Profile ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(UUID userId) {
        User user = findActiveUser(userId);
        return toProfileResponse(user, true);
    }

    // ── Get Public Profile ────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public UserProfileResponse getPublicProfile(String username) {
        User user = userRepository.findByUsername(username.toLowerCase())
                .filter(User::getIsActive)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return toProfileResponse(user, false);
    }

    // ── Update Profile ────────────────────────────────────────────────────────

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest req) {
        User user = findActiveUser(userId);

        if (req.getFullName()    != null) user.setFullName(req.getFullName());
        if (req.getBio()         != null) user.setBio(req.getBio());
        if (req.getUniversity()  != null) user.setUniversity(req.getUniversity());
        if (req.getDepartment()  != null) user.setDepartment(req.getDepartment());
        if (req.getSkills()      != null) user.setSkills(req.getSkills());
        if (req.getGithubUrl()   != null) user.setGithubUrl(req.getGithubUrl());
        if (req.getLinkedinUrl() != null) user.setLinkedinUrl(req.getLinkedinUrl());
        if (req.getWebsiteUrl()  != null) user.setWebsiteUrl(req.getWebsiteUrl());

        userRepository.save(user);
        log.info("Profile updated for user: {}", userId);
        return toProfileResponse(user, true);
    }

    // ── Upload Avatar ─────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse uploadAvatar(UUID userId, MultipartFile file) {
        if (file.isEmpty()) throw new BadRequestException("File is empty");

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BadRequestException("Only image files are allowed");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new BadRequestException("File size must not exceed 5MB");
        }

        User user = findActiveUser(userId);
        String avatarUrl = cloudinaryService.uploadImage(file, "avatars/" + userId);
        user.setAvatarUrl(avatarUrl);
        userRepository.save(user);

        return new MessageResponse("Avatar updated successfully");
    }

    // ── Soft Delete Account ───────────────────────────────────────────────────

    @Transactional
    public MessageResponse deleteAccount(UUID userId) {
        User user = findActiveUser(userId);
        user.setIsActive(false);
        // Anonymize PII
        user.setEmail("deleted_" + userId + "@deleted.invalid");
        user.setBio(null);
        user.setAvatarUrl(null);
        user.setCoverUrl(null);
        user.setGithubUrl(null);
        user.setLinkedinUrl(null);
        user.setWebsiteUrl(null);
        userRepository.save(user);
        log.info("Account soft-deleted: {}", userId);
        return new MessageResponse("Account deleted successfully");
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private User findActiveUser(UUID userId) {
        return userRepository.findActiveById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserProfileResponse toProfileResponse(User user, boolean includePrivate) {
        long followers = followRepository.countFollowers(user.getId());
        long following = followRepository.countFollowing(user.getId());

        UserProfileResponse.UserProfileResponseBuilder builder = UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .bio(user.getBio())
                .avatarUrl(user.getAvatarUrl())
                .coverUrl(user.getCoverUrl())
                .university(user.getUniversity())
                .department(user.getDepartment())
                .skills(user.getSkills())
                .githubUrl(user.getGithubUrl())
                .linkedinUrl(user.getLinkedinUrl())
                .websiteUrl(user.getWebsiteUrl())
                .role(user.getRole())
                .verificationLevel(user.getVerificationLevel())
                .reputationScore(user.getReputationScore())
                .followersCount(followers)
                .followingCount(following)
                .createdAt(user.getCreatedAt());

        if (includePrivate) {
            builder.email(user.getEmail())
                   .isEmailVerified(user.getIsEmailVerified());
        }

        return builder.build();
    }
}
