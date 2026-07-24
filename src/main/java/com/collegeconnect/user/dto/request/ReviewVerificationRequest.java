package com.collegeconnect.user.dto.request;
import com.collegeconnect.user.entity.UserVerification;
import jakarta.validation.constraints.*; import lombok.Data;
@Data public class ReviewVerificationRequest {
    @NotNull private UserVerification.Status status;
    private String rejectionReason;
}
