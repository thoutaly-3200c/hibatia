package com.collegeconnect.user.dto.request;
import jakarta.validation.constraints.*; import lombok.Data; import java.util.Set;
@Data public class UpdateProfileRequest {
    @Size(min=2,max=100) private String fullName;
    @Size(max=300) private String bio;
    @Size(max=100) private String university;
    @Size(max=100) private String department;
    private Set<String> skills;
    private String githubUrl;
    private String linkedinUrl;
    private String websiteUrl;
}
