package com.collegeconnect.user.dto.response;
import com.collegeconnect.user.entity.UserVerification; import lombok.*; import java.time.Instant; import java.util.UUID;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class VerificationStatusResponse {
    private UUID id; private UserVerification.VerificationType verificationType;
    private UserVerification.Status status; private String rejectionReason;
    private Instant submittedAt; private Instant reviewedAt;
}
