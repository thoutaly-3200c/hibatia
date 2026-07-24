package com.collegeconnect.user.service;

import com.collegeconnect.user.dto.request.*;
import com.collegeconnect.user.dto.response.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import com.collegeconnect.user.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisTemplate<String, String> redisTemplate;
    private final EmailService emailService;

    private static final String OTP_PREFIX           = "otp:email:";
    private static final String RESET_TOKEN_PREFIX   = "reset:token:";
    private static final String REFRESH_TOKEN_PREFIX = "refresh:token:";
    private static final String BLACKLIST_PREFIX      = "blacklist:token:";

    // ── Register ─────────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse register(RegisterRequest req) {


        log.info("New user try register: ");
        if (userRepository.existsByEmail(req.getEmail().toLowerCase())) {
            throw new ConflictException("Email already registered");
        }
        if (userRepository.existsByUsername(req.getUsername().toLowerCase())) {
            throw new ConflictException("Username already taken");
        }

        User user = User.builder()
                .email(req.getEmail().toLowerCase())
                .username(req.getUsername().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .fullName(req.getFullName())
                .university(req.getUniversity())
                .department(req.getDepartment())
                .build();

        userRepository.save(user);

        String otp = generateOtp();
        redisTemplate.opsForValue().set(OTP_PREFIX + user.getEmail(), otp, Duration.ofMinutes(10));
        emailService.sendVerificationEmail(user.getEmail(), user.getFullName(), otp);

        log.info("New user registered: {}", user.getEmail());
        return new MessageResponse("Registration successful. Please check your email for the verification code.");
    }

    // ── Verify Email ──────────────────────────────────────────────────────────

    @Transactional
    public AuthResponse verifyEmail(VerifyEmailRequest req) {
        String key = OTP_PREFIX + req.getEmail().toLowerCase();
        String storedOtp = redisTemplate.opsForValue().get(key);

        if (storedOtp == null || !storedOtp.equals(req.getOtp())) {
            throw new BadRequestException("Invalid or expired verification code");
        }

        User user = userRepository.findByEmail(req.getEmail().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setIsEmailVerified(true);
        userRepository.save(user);
        redisTemplate.delete(key);

        log.info("Email verified for: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    public MessageResponse resendVerification(ResendVerificationRequest req) {
        userRepository.findByEmail(req.getEmail().toLowerCase()).ifPresent(user -> {
            if (!user.getIsEmailVerified()) {
                String otp = generateOtp();
                redisTemplate.opsForValue().set(
                        OTP_PREFIX + user.getEmail(), otp, Duration.ofMinutes(10)
                );
                emailService.sendVerificationEmail(user.getEmail(), user.getFullName(), otp);
                log.info("Resent verification code to: {}", user.getEmail());
            }
        });
        return new MessageResponse("If this email is registered and not yet verified, a new code has been sent.");
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    public AuthResponse login(LoginRequest req) {
        log.info("User try to log in: {}");
        User user = userRepository.findByEmail(req.getEmail().toLowerCase())
                // Return generic message to prevent email enumeration
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (!user.getIsEmailVerified()) {
            throw new UnauthorizedException("Please verify your email before logging in");
        }
        if (!user.getIsActive()) {
            throw new UnauthorizedException("Account is deactivated");
        }

        log.info("User logged in: {}", user.getEmail());
        return buildAuthResponse(user);
    }

    // ── Refresh Token ─────────────────────────────────────────────────────────

    public AuthResponse refreshToken(RefreshTokenRequest req) {
        String refreshToken = req.getRefreshToken();

        if (!jwtTokenProvider.validateToken(refreshToken) || !jwtTokenProvider.isRefreshToken(refreshToken)) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        // Check it's still in Redis (not been rotated out)
        UUID userId = jwtTokenProvider.extractUserId(refreshToken);
        String storedToken = redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + userId);

        if (!refreshToken.equals(storedToken)) {
            // Possible token theft — invalidate all tokens for this user
            redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
            throw new UnauthorizedException("Refresh token has been rotated. Please log in again.");
        }

        User user = userRepository.findActiveById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        // Rotate: delete old, store new
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
        return buildAuthResponse(user);
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    public MessageResponse logout(String accessToken, UUID userId) {
        // Blacklist the access token until its natural expiry
        redisTemplate.opsForValue().set(
                BLACKLIST_PREFIX + accessToken, "1",
                Duration.ofMillis(jwtTokenProvider.getRefreshTokenExpiryMs())
        );
        // Remove refresh token
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);
        return new MessageResponse("Logged out successfully");
    }

    // ── Forgot Password ───────────────────────────────────────────────────────

    public MessageResponse forgotPassword(ForgotPasswordRequest req) {
        userRepository.findByEmail(req.getEmail().toLowerCase()).ifPresent(user -> {
            String token = UUID.randomUUID().toString();
            redisTemplate.opsForValue().set(
                    RESET_TOKEN_PREFIX + token, user.getId().toString(), Duration.ofMinutes(30)
            );
            emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), token);
        });
        // Always return the same message (prevent enumeration)
        return new MessageResponse("If this email is registered, a reset link has been sent.");
    }

    // ── Reset Password ────────────────────────────────────────────────────────

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest req) {
        String key = RESET_TOKEN_PREFIX + req.getToken();
        String userId = redisTemplate.opsForValue().get(key);

        if (userId == null) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        redisTemplate.delete(key);

        // Invalidate all active sessions for this user
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + userId);

        log.info("Password reset for user: {}", user.getEmail());
        return new MessageResponse("Password reset successfully. Please log in.");
    }

    // ── Private Helpers ───────────────────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getRole().name(), user.getReputationScore()
        );
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        // Store refresh token in Redis (rotation support)
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + user.getId(), refreshToken,
                Duration.ofMillis(jwtTokenProvider.getRefreshTokenExpiryMs())
        );

        UserSummaryResponse summary = UserSummaryResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole())
                .verificationLevel(user.getVerificationLevel())
                .reputationScore(user.getReputationScore())
                .build();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .user(summary)
                .build();
    }

    private String generateOtp() {
        SecureRandom random = new SecureRandom();
        return String.format("%06d", random.nextInt(1_000_000));
    }
}
