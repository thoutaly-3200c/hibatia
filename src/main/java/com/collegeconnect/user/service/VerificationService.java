package com.collegeconnect.user.service;

import com.collegeconnect.user.dto.request.*;
import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.entity.*;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationService {

    private final UserRepository             userRepository;
    private final UserVerificationRepository verificationRepository;

    // ── Submit Verification Document ──────────────────────────────────────────

    @Transactional
    public MessageResponse submitVerification(UUID userId, SubmitVerificationRequest req) {
        // Block re-submission if there's already a pending request of same type
        if (verificationRepository.existsByUserIdAndStatus(userId, UserVerification.Status.PENDING)) {
            throw new ConflictException("You already have a pending verification request");
        }

        User user = userRepository.findActiveById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UserVerification verification = UserVerification.builder()
                .user(user)
                .verificationType(req.getVerificationType())
                .documentUrl(req.getDocumentUrl())
                .build();

        verificationRepository.save(verification);
        log.info("Verification submitted by user {} for type {}", userId, req.getVerificationType());

        return new MessageResponse("Verification request submitted. You will be notified once reviewed.");
    }

    // ── Get Own Verification Status ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<VerificationStatusResponse> getMyVerificationStatus(UUID userId) {
        return verificationRepository.findByUserId(userId)
                .stream()
                .map(this::toStatusResponse)
                .collect(Collectors.toList());
    }

    // ── Admin: List Pending Requests ──────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<VerificationStatusResponse> listPendingVerifications(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("submittedAt").ascending());
        return verificationRepository
                .findByStatus(UserVerification.Status.PENDING, pageable)
                .map(this::toStatusResponse);
    }

    // ── Admin: Approve or Reject ───────────────────────────────────────────────

    @Transactional
    public MessageResponse reviewVerification(UUID verificationId, UUID adminId, ReviewVerificationRequest req) {
        UserVerification verification = verificationRepository.findById(verificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Verification request not found"));

        if (verification.getStatus() != UserVerification.Status.PENDING) {
            throw new BadRequestException("This request has already been reviewed");
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        verification.setStatus(req.getStatus());
        verification.setReviewedBy(admin);
        verification.setReviewedAt(Instant.now());

        if (req.getStatus() == UserVerification.Status.REJECTED) {
            verification.setRejectionReason(req.getRejectionReason());
        }

        verificationRepository.save(verification);

        // If approved — upgrade user's verification level
        if (req.getStatus() == UserVerification.Status.APPROVED) {
            upgradeUserVerificationLevel(verification.getUser(), verification.getVerificationType());
        }

        log.info("Verification {} {} by admin {}", verificationId, req.getStatus(), adminId);
        return new MessageResponse("Verification request " + req.getStatus().name().toLowerCase());
    }

    // ── Private: Upgrade User Level ───────────────────────────────────────────

    private void upgradeUserVerificationLevel(User user, UserVerification.VerificationType type) {
        User.VerificationLevel newLevel = switch (type) {
            case STUDENT    -> User.VerificationLevel.STUDENT_VERIFIED;
            case GRADUATE   -> User.VerificationLevel.GRADUATE;
            case RESEARCHER -> User.VerificationLevel.RESEARCHER;
            case PROFESSOR  -> User.VerificationLevel.PROFESSOR;
        };
        user.setVerificationLevel(newLevel);
        userRepository.save(user);
    }

    private VerificationStatusResponse toStatusResponse(UserVerification v) {
        return VerificationStatusResponse.builder()
                .id(v.getId())
                .verificationType(v.getVerificationType())
                .status(v.getStatus())
                .rejectionReason(v.getRejectionReason())
                .submittedAt(v.getSubmittedAt())
                .reviewedAt(v.getReviewedAt())
                .build();
    }
}
