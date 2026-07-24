//package com.collegeconnect.user.dto.request;
//
//import jakarta.validation.constraints.*;
//import lombok.Data;
//
//// ─────────────────────────────────────────────
////  Auth Requests
//// ─────────────────────────────────────────────
//
//@Data
//class RegisterRequest {
//    @NotBlank @Email(message = "Invalid email format")
//    private String email;
//
//    @NotBlank @Size(min = 3, max = 50, message = "Username must be 3-50 characters")
//    @Pattern(regexp = "^[a-z0-9_]+$", message = "Username: lowercase letters, numbers, underscores only")
//    private String username;
//
//    @NotBlank @Size(min = 8, max = 128, message = "Password must be 8-128 characters")
//    @Pattern(regexp = "^(?=.*[0-9])(?=.*[!@#$%^&*]).*$",
//             message = "Password must contain at least one number and one special character")
//    private String password;
//
//    @NotBlank @Size(min = 2, max = 100, message = "Full name required")
//    private String fullName;
//
//    @Size(max = 100)
//    private String university;
//
//    @Size(max = 100)
//    private String department;
//}
//
//@Data
//class VerifyEmailRequest {
//    @NotBlank private String email;
//    @NotBlank @Size(min = 6, max = 6, message = "OTP must be 6 digits") private String otp;
//}
//
//@Data
//class LoginRequest {
//    @NotBlank @Email private String email;
//    @NotBlank private String password;
//}
//
//@Data
//class RefreshTokenRequest {
//    @NotBlank private String refreshToken;
//}
//
//@Data
//class ForgotPasswordRequest {
//    @NotBlank @Email private String email;
//}
//
//@Data
//class ResetPasswordRequest {
//    @NotBlank private String token;
//    @NotBlank @Size(min = 8, max = 128)
//    @Pattern(regexp = "^(?=.*[0-9])(?=.*[!@#$%^&*]).*$",
//             message = "Password must contain at least one number and one special character")
//    private String newPassword;
//}
