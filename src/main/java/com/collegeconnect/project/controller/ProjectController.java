package com.collegeconnect.project.controller;
import com.collegeconnect.project.entity.*; import com.collegeconnect.project.service.ProjectService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import lombok.*; import org.springframework.data.domain.Page;
import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.time.Instant; import java.util.*; import java.util.UUID;

@RestController @RequestMapping("/projects") @RequiredArgsConstructor
public class ProjectController {
    private final ProjectService svc;

    @PostMapping
    public ResponseEntity<Project> create(@AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody CreateProjectReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(
            UUID.fromString(me.getUsername()), req.getName(), req.getDescription(),
            req.getType(), req.getCommunityId(), req.getRepoUrl(), req.getDemoUrl(), req.getTags()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Project> get(@PathVariable UUID id) { return ResponseEntity.ok(svc.getById(id)); }

    @PatchMapping("/{id}")
    public ResponseEntity<Project> update(@AuthenticationPrincipal UserDetails me, @PathVariable UUID id,
            @RequestBody UpdateProjectReq req) {
        return ResponseEntity.ok(svc.update(id, UUID.fromString(me.getUsername()),
            req.getName(), req.getDescription(), req.getStatus(), req.getRepoUrl(), req.getDemoUrl()));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<Page<Project>> byCommunity(@PathVariable UUID communityId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getByCommunity(communityId, page, size));
    }

    @GetMapping("/seeking")
    public ResponseEntity<Page<Project>> seeking(
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getSeeking(page, size));
    }

    @PostMapping("/{id}/contributors")
    public ResponseEntity<MessageResponse> addContributor(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @RequestParam UUID userId, @RequestParam(required=false) String contribution) {
        svc.addContributor(id, UUID.fromString(me.getUsername()), userId, contribution);
        return ResponseEntity.ok(new MessageResponse("Contributor added"));
    }

    @DeleteMapping("/{id}/contributors/{userId}")
    public ResponseEntity<MessageResponse> removeContributor(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @PathVariable UUID userId) {
        svc.removeContributor(id, UUID.fromString(me.getUsername()), userId);
        return ResponseEntity.ok(new MessageResponse("Contributor removed"));
    }

    @GetMapping("/{id}/contributors")
    public ResponseEntity<List<ProjectContributor>> contributors(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getContributors(id));
    }

    @PostMapping("/{id}/milestones")
    public ResponseEntity<ProjectMilestone> addMilestone(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @Valid @RequestBody MilestoneReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.addMilestone(
            id, UUID.fromString(me.getUsername()), req.getTitle(), req.getDescription(),
            req.getDueDate(), req.getOrder()));
    }

    @PatchMapping("/milestones/{milestoneId}/status")
    public ResponseEntity<ProjectMilestone> updateMilestone(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID milestoneId, @RequestParam ProjectMilestone.MilestoneStatus status) {
        return ResponseEntity.ok(svc.updateMilestoneStatus(milestoneId, UUID.fromString(me.getUsername()), status));
    }

    @GetMapping("/{id}/milestones")
    public ResponseEntity<List<ProjectMilestone>> milestones(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getMilestones(id));
    }

    @Data static class CreateProjectReq {
        @NotBlank @Size(max=200) String name; @Size(max=2000) String description;
        Project.ProjectType type; UUID communityId; String repoUrl; String demoUrl; Set<String> tags;
    }
    @Data static class UpdateProjectReq {
        String name; String description; Project.ProjectStatus status; String repoUrl; String demoUrl;
    }
    @Data static class MilestoneReq {
        @NotBlank @Size(max=200) String title; @Size(max=1000) String description;
        Instant dueDate; int order;
    }
}
