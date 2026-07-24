package com.collegeconnect.user.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank @Email(message = "Invalid email format")
    private String email;

    @NotBlank @Size(min = 3, max = 50)
    @Pattern(regexp = "^[a-z0-9_]+$", message = "Username: lowercase letters, numbers, underscores only")
    private String username;

    @NotBlank @Size(min = 8, max = 128)
    @Pattern(regexp = "^(?=.*[0-9])(?=.*[!@#$%^&*]).*$",
             message = "Password must contain at least one number and one special character")
    private String password;

    @NotBlank @Size(min = 2, max = 100)
    private String fullName;

    @Size(max = 100) private String university;
    @Size(max = 100) private String department;
}
