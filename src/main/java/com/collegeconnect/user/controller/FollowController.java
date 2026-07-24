package com.collegeconnect.user.controller;

import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.service.FollowService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @PostMapping("/{id}/follow")
    public ResponseEntity<MessageResponse> follow(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(followService.follow(UUID.fromString(me.getUsername()), id));
    }

    @DeleteMapping("/{id}/follow")
    public ResponseEntity<MessageResponse> unfollow(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(followService.unfollow(UUID.fromString(me.getUsername()), id));
    }

    @PostMapping("/{id}/block")
    public ResponseEntity<MessageResponse> block(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(followService.block(UUID.fromString(me.getUsername()), id));
    }

    @DeleteMapping("/{id}/block")
    public ResponseEntity<MessageResponse> unblock(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(followService.unblock(UUID.fromString(me.getUsername()), id));
    }

    @GetMapping("/{id}/followers")
    public ResponseEntity<Page<UserSummaryResponse>> getFollowers(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(followService.getFollowers(id, page, size));
    }

    @GetMapping("/{id}/following")
    public ResponseEntity<Page<UserSummaryResponse>> getFollowing(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(followService.getFollowing(id, page, size));
    }
}
