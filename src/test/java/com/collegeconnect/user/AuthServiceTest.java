package com.collegeconnect.user;

import com.collegeconnect.user.dto.request.LoginRequest;
import com.collegeconnect.user.dto.request.RegisterRequest;
import com.collegeconnect.user.dto.response.AuthResponse;
import com.collegeconnect.user.dto.response.MessageResponse;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.ConflictException;
import com.collegeconnect.user.exception.UnauthorizedException;
import com.collegeconnect.user.repository.UserRepository;
import com.collegeconnect.user.security.JwtTokenProvider;
import com.collegeconnect.user.service.AuthService;
import com.collegeconnect.user.service.EmailService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock RedisTemplate<String, String> redisTemplate;
    @Mock ValueOperations<String, String> valueOps;
    @Mock EmailService emailService;

    @InjectMocks AuthService authService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }

    // ── Register ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("register — success — sends OTP email")
    void register_success() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("test@university.edu");
        req.setUsername("testuser");
        req.setPassword("Secret@123");
        req.setFullName("Test User");

        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        MessageResponse response = authService.register(req);

        assertThat(response.getMessage()).contains("verification");
        verify(emailService).sendVerificationEmail(anyString(), anyString(), anyString());
        verify(valueOps).set(contains("otp:email:"), anyString(), any());
    }

    @Test
    @DisplayName("register — duplicate email — throws ConflictException")
    void register_duplicateEmail_throws() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("existing@university.edu");
        req.setUsername("newuser");
        req.setPassword("Secret@123");
        req.setFullName("Test");

        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Email");
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("login — valid credentials — returns tokens")
    void login_success() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("test@uni.edu")
                .passwordHash("hashed")
                .isEmailVerified(true)
                .isActive(true)
                .role(User.Role.STUDENT)
                .verificationLevel(User.VerificationLevel.UNVERIFIED)
                .reputationScore(0)
                .build();

        LoginRequest req = new LoginRequest();
        req.setEmail("test@uni.edu");
        req.setPassword("Secret@123");

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any(), anyString(), anyInt())).thenReturn("access_token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh_token");
        when(jwtTokenProvider.getRefreshTokenExpiryMs()).thenReturn(2592000000L);

        AuthResponse response = authService.login(req);

        assertThat(response.getAccessToken()).isEqualTo("access_token");
        assertThat(response.getUser()).isNotNull();
    }

    @Test
    @DisplayName("login — wrong password — throws UnauthorizedException")
    void login_wrongPassword_throws() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("test@uni.edu")
                .passwordHash("hashed")
                .isEmailVerified(true)
                .isActive(true)
                .role(User.Role.STUDENT)
                .build();

        LoginRequest req = new LoginRequest();
        req.setEmail("test@uni.edu");
        req.setPassword("WrongPass@1");

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid");
    }

    @Test
    @DisplayName("login — unverified email — throws UnauthorizedException")
    void login_unverifiedEmail_throws() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("test@uni.edu")
                .passwordHash("hashed")
                .isEmailVerified(false)
                .isActive(true)
                .role(User.Role.STUDENT)
                .build();

        LoginRequest req = new LoginRequest();
        req.setEmail("test@uni.edu");
        req.setPassword("Secret@123");

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("verify");
    }
}
