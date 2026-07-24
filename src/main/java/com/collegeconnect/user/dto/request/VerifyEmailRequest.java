package com.collegeconnect.user.dto.request;
import jakarta.validation.constraints.*; import lombok.Data;
@Data public class VerifyEmailRequest {
    @NotBlank private String email;
    @NotBlank @Size(min=6,max=6) private String otp;
}
