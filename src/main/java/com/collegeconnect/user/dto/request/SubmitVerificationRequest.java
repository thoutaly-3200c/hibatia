package com.collegeconnect.user.dto.request;
import com.collegeconnect.user.entity.UserVerification;
import jakarta.validation.constraints.*; import lombok.Data;
@Data public class SubmitVerificationRequest {
    @NotNull private UserVerification.VerificationType verificationType;
    @NotBlank private String documentUrl;
}
