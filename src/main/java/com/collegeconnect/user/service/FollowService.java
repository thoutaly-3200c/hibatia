package com.collegeconnect.user.service;

import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.entity.*;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final UserRepository       userRepository;
    private final UserFollowRepository followRepository;
    private final UserBlockRepository  blockRepository;

    // ── Follow ────────────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse follow(UUID followerId, UUID targetId) {
        if (followerId.equals(targetId)) throw new BadRequestException("Cannot follow yourself");

        User follower = findUser(followerId);
        User target   = findUser(targetId);

        if (blockRepository.existsByBlockerIdAndBlockedId(targetId, followerId)) {
            throw new BadRequestException("Unable to follow this user");
        }
        if (followRepository.existsByFollowerIdAndFollowingId(followerId, targetId)) {
            throw new ConflictException("Already following this user");
        }

        UserFollow follow = UserFollow.builder()
                .follower(follower)
                .following(target)
                .createdAt(Instant.now())
                .build();
        followRepository.save(follow);

        return new MessageResponse("Now following @" + target.getUsername());
    }

    // ── Unfollow ──────────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse unfollow(UUID followerId, UUID targetId) {
        UserFollow follow = followRepository
                .findByFollowerIdAndFollowingId(followerId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Not following this user"));
        followRepository.delete(follow);
        return new MessageResponse("Unfollowed successfully");
    }

    // ── Block ─────────────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse block(UUID blockerId, UUID targetId) {
        if (blockerId.equals(targetId)) throw new BadRequestException("Cannot block yourself");

        User blocker = findUser(blockerId);
        User target  = findUser(targetId);

        if (blockRepository.existsByBlockerIdAndBlockedId(blockerId, targetId)) {
            throw new ConflictException("Already blocking this user");
        }

        // Remove any follow relationships between them
        followRepository.findByFollowerIdAndFollowingId(blockerId, targetId).ifPresent(followRepository::delete);
        followRepository.findByFollowerIdAndFollowingId(targetId, blockerId).ifPresent(followRepository::delete);

        UserBlock block = UserBlock.builder()
                .blocker(blocker)
                .blocked(target)
                .createdAt(Instant.now())
                .build();
        blockRepository.save(block);

        return new MessageResponse("User blocked");
    }

    // ── Unblock ───────────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse unblock(UUID blockerId, UUID targetId) {
        UserBlock block = blockRepository
                .findByBlockerIdAndBlockedId(blockerId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Not blocking this user"));
        blockRepository.delete(block);
        return new MessageResponse("User unblocked");
    }

    // ── Get Followers ─────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<UserSummaryResponse> getFollowers(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<UserFollow> follows = followRepository.findByFollowingId(userId, pageable);
        return follows.map(f -> toSummary(f.getFollower()));
    }

    // ── Get Following ─────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<UserSummaryResponse> getFollowing(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<UserFollow> follows = followRepository.findByFollowerId(userId, pageable);
        return follows.map(f -> toSummary(f.getFollowing()));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private User findUser(UUID id) {
        return userRepository.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private UserSummaryResponse toSummary(User u) {
        return UserSummaryResponse.builder()
                .id(u.getId())
                .username(u.getUsername())
                .fullName(u.getFullName())
                .avatarUrl(u.getAvatarUrl())
                .role(u.getRole())
                .verificationLevel(u.getVerificationLevel())
                .reputationScore(u.getReputationScore())
                .build();
    }
}
