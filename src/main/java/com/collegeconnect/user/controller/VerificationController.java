package com.collegeconnect.user.controller;

import com.collegeconnect.user.dto.request.*;
import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.service.VerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    @PostMapping("/verification/submit")
    public ResponseEntity<MessageResponse> submit(
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody SubmitVerificationRequest req) {
        UUID userId = UUID.fromString(me.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(verificationService.submitVerification(userId, req));
    }

    @GetMapping("/verification/status")
    public ResponseEntity<List<VerificationStatusResponse>> myStatus(
            @AuthenticationPrincipal UserDetails me) {
        UUID userId = UUID.fromString(me.getUsername());
        return ResponseEntity.ok(verificationService.getMyVerificationStatus(userId));
    }

    @GetMapping("/admin/verifications")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<VerificationStatusResponse>> listPending(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(verificationService.listPendingVerifications(page, size));
    }

    @PatchMapping("/admin/verifications/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> review(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody ReviewVerificationRequest req) {
        UUID adminId = UUID.fromString(me.getUsername());
        return ResponseEntity.ok(verificationService.reviewVerification(id, adminId, req));
    }
}
