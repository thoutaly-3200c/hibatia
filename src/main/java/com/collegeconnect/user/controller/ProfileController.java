package com.collegeconnect.user.controller;

import com.collegeconnect.user.dto.request.UpdateProfileRequest;
import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.service.UserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserProfileService profileService;

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        return ResponseEntity.ok(profileService.getMyProfile(userId));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UpdateProfileRequest req) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        return ResponseEntity.ok(profileService.updateProfile(userId, req));
    }

    @PostMapping("/me/avatar")
    public ResponseEntity<MessageResponse> uploadAvatar(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        return ResponseEntity.ok(profileService.uploadAvatar(userId, file));
    }

    @DeleteMapping("/me")
    public ResponseEntity<MessageResponse> deleteAccount(
            @AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = UUID.fromString(userDetails.getUsername());
        return ResponseEntity.ok(profileService.deleteAccount(userId));
    }

    @GetMapping("/{username}")
    public ResponseEntity<UserProfileResponse> getPublicProfile(@PathVariable String username) {
        return ResponseEntity.ok(profileService.getPublicProfile(username));
    }
}
