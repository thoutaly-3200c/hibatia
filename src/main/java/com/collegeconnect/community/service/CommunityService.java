package com.collegeconnect.community.service;

import com.collegeconnect.community.entity.*;
import com.collegeconnect.community.repository.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class CommunityService {

    private final CommunityRepository       communityRepo;
    private final CommunityMemberRepository memberRepo;
    private final UserRepository            userRepo;

    // ── Create ────────────────────────────────────────────────────────────────
    @Transactional
    public Community create(UUID userId, String name, String description,
                            String category, Community.Visibility visibility) {
        String slug = toSlug(name);
        if (communityRepo.existsBySlug(slug))
            throw new ConflictException("A community with this name already exists");

        User creator = findUser(userId);
        Community community = Community.builder()
                .name(name).slug(slug).description(description)
                .category(category).visibility(visibility)
                .createdBy(creator).build();
        communityRepo.save(community);

        // Creator auto-joins as ADMIN
        memberRepo.save(CommunityMember.builder()
                .community(community).user(creator)
                .role(CommunityMember.MemberRole.ADMIN)
                .status(CommunityMember.MemberStatus.ACTIVE)
                .joinedAt(Instant.now()).build());
        communityRepo.updateMemberCount(community.getId(), 1);

        log.info("Community created: {} by {}", slug, userId);
        return community;
    }

    // ── Update ────────────────────────────────────────────────────────────────
    @Transactional
    public Community update(UUID communityId, UUID userId, String name,
                            String description, String category) {
        Community c = findActive(communityId);
        requireAdminOrModerator(communityId, userId);
        if (name        != null) c.setName(name);
        if (description != null) c.setDescription(description);
        if (category    != null) c.setCategory(category);
        return communityRepo.save(c);
    }

    // ── Delete (soft) ─────────────────────────────────────────────────────────
    @Transactional
    public void delete(UUID communityId, UUID userId) {
        Community c = findActive(communityId);
        requireAdmin(communityId, userId);
        c.setIsActive(false);
        communityRepo.save(c);
    }

    // ── Join ──────────────────────────────────────────────────────────────────
    @Transactional
    public void join(UUID communityId, UUID userId) {
        Community c = findActive(communityId);
        if (memberRepo.existsByCommunityIdAndUserId(communityId, userId))
            throw new ConflictException("Already a member");
        User user = findUser(userId);
        CommunityMember.MemberStatus status = c.getVisibility() == Community.Visibility.INVITE_ONLY
                ? CommunityMember.MemberStatus.PENDING
                : CommunityMember.MemberStatus.ACTIVE;
        memberRepo.save(CommunityMember.builder()
                .community(c).user(user).role(CommunityMember.MemberRole.MEMBER)
                .status(status).joinedAt(Instant.now()).build());
        if (status == CommunityMember.MemberStatus.ACTIVE)
            communityRepo.updateMemberCount(communityId, 1);
    }

    // ── Leave ─────────────────────────────────────────────────────────────────
    @Transactional
    public void leave(UUID communityId, UUID userId) {
        CommunityMember member = memberRepo.findByCommunityIdAndUserId(communityId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Not a member"));
        if (member.getRole() == CommunityMember.MemberRole.ADMIN)
            throw new BadRequestException("Admin cannot leave — transfer admin role first");
        memberRepo.delete(member);
        communityRepo.updateMemberCount(communityId, -1);
    }

    // ── Change Member Role ────────────────────────────────────────────────────
    @Transactional
    public void changeMemberRole(UUID communityId, UUID adminId, UUID targetUserId,
                                 CommunityMember.MemberRole newRole) {
        requireAdmin(communityId, adminId);
        CommunityMember member = memberRepo.findByCommunityIdAndUserId(communityId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        member.setRole(newRole);
        memberRepo.save(member);
    }

    // ── Ban / Unban ───────────────────────────────────────────────────────────
    @Transactional
    public void banMember(UUID communityId, UUID modId, UUID targetId) {
        requireAdminOrModerator(communityId, modId);
        CommunityMember member = memberRepo.findByCommunityIdAndUserId(communityId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        member.setStatus(CommunityMember.MemberStatus.BANNED);
        memberRepo.save(member);
        communityRepo.updateMemberCount(communityId, -1);
    }

    // ── Query ─────────────────────────────────────────────────────────────────
    public Page<Community> listPublic(int page, int size) {
        return communityRepo.findByIsActiveTrueAndVisibility(
                Community.Visibility.PUBLIC, PageRequest.of(page, size, Sort.by("memberCount").descending()));
    }

    public Page<Community> search(String q, int page, int size) {
        return communityRepo.search(q, PageRequest.of(page, size));
    }

    public Community getBySlug(String slug) {
        return communityRepo.findBySlugAndIsActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Community not found: " + slug));
    }

    public Page<CommunityMember> getMembers(UUID communityId, int page, int size) {
        return memberRepo.findByCommunityIdAndStatus(communityId,
                CommunityMember.MemberStatus.ACTIVE, PageRequest.of(page, size));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private Community findActive(UUID id) {
        return communityRepo.findById(id).filter(Community::getIsActive)
                .orElseThrow(() -> new ResourceNotFoundException("Community not found"));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void requireAdmin(UUID communityId, UUID userId) {
        if (!memberRepo.existsByCommunityIdAndUserIdAndRole(communityId, userId, CommunityMember.MemberRole.ADMIN))
            throw new ForbiddenException("Only community admin can perform this action");
    }

    private void requireAdminOrModerator(UUID communityId, UUID userId) {
        boolean isAdmin = memberRepo.existsByCommunityIdAndUserIdAndRole(communityId, userId, CommunityMember.MemberRole.ADMIN);
        boolean isMod   = memberRepo.existsByCommunityIdAndUserIdAndRole(communityId, userId, CommunityMember.MemberRole.MODERATOR);
        if (!isAdmin && !isMod) throw new ForbiddenException("Insufficient permissions");
    }

    public boolean isMember(UUID communityId, UUID userId) {
        return memberRepo.existsByCommunityIdAndUserId(communityId, userId);
    }

    private String toSlug(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
