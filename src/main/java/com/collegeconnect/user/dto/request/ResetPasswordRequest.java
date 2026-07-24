package com.collegeconnect.user.dto.request;
import jakarta.validation.constraints.*; import lombok.Data;
@Data public class ResetPasswordRequest {
    @NotBlank private String token;
    @NotBlank @Size(min=8,max=128)
    @Pattern(regexp="^(?=.*[0-9])(?=.*[!@#$%^&*]).*$") private String newPassword;
}
