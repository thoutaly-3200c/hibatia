package com.collegeconnect.community.controller;

import com.collegeconnect.community.entity.*;
import com.collegeconnect.community.service.CommunityService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/communities")
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService svc;

    @GetMapping
    public ResponseEntity<Page<Community>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.listPublic(page, size));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<Community>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.search(q, page, size));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<Community> get(@PathVariable String slug) {
        return ResponseEntity.ok(svc.getBySlug(slug));
    }

    @PostMapping
    public ResponseEntity<Community> create(
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody CreateCommunityRequest req) {
        UUID uid = UUID.fromString(me.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(svc.create(uid, req.getName(), req.getDescription(),
                        req.getCategory(), req.getVisibility()));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Community> update(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestBody UpdateCommunityRequest req) {
        UUID uid = UUID.fromString(me.getUsername());
        return ResponseEntity.ok(svc.update(id, uid, req.getName(), req.getDescription(), req.getCategory()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> delete(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        svc.delete(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Community deleted"));
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<MessageResponse> join(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        svc.join(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Joined community"));
    }

    @DeleteMapping("/{id}/leave")
    public ResponseEntity<MessageResponse> leave(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        svc.leave(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Left community"));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<Page<CommunityMember>> members(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.getMembers(id, page, size));
    }

    @PatchMapping("/{id}/members/{userId}/role")
    public ResponseEntity<MessageResponse> changeRole(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @PathVariable UUID userId,
            @RequestParam CommunityMember.MemberRole role) {
        svc.changeMemberRole(id, UUID.fromString(me.getUsername()), userId, role);
        return ResponseEntity.ok(new MessageResponse("Role updated"));
    }

    @PostMapping("/{id}/members/{userId}/ban")
    public ResponseEntity<MessageResponse> ban(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @PathVariable UUID userId) {
        svc.banMember(id, UUID.fromString(me.getUsername()), userId);
        return ResponseEntity.ok(new MessageResponse("Member banned"));
    }

    // ── Inline DTOs ───────────────────────────────────────────────────────────
    @Data static class CreateCommunityRequest {
        @NotBlank @Size(min = 3, max = 100) String name;
        @Size(max = 1000) String description;
        @Size(max = 60) String category;
        Community.Visibility visibility = Community.Visibility.PUBLIC;
    }

    @Data static class UpdateCommunityRequest {
        @Size(min = 3, max = 100) String name;
        @Size(max = 1000) String description;
        @Size(max = 60) String category;
    }
}
