package com.collegeconnect.topic.controller;

import com.collegeconnect.topic.entity.*; import com.collegeconnect.topic.service.TopicService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import lombok.*; import org.springframework.data.domain.Page;
import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.*; import java.util.UUID;

@RestController @RequiredArgsConstructor
public class TopicController {
    private final TopicService svc;

    @GetMapping("/communities/{communityId}/topics")
    public ResponseEntity<Page<Topic>> list(@PathVariable UUID communityId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getByCommunity(communityId, page, size));
    }

    @GetMapping("/topics/{slug}")
    public ResponseEntity<Topic> get(@PathVariable String slug) {
        return ResponseEntity.ok(svc.getBySlug(slug));
    }

    @PostMapping("/communities/{communityId}/topics")
    public ResponseEntity<Topic> create(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID communityId, @Valid @RequestBody CreateTopicReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            svc.createTopic(communityId, UUID.fromString(me.getUsername()),
                req.getName(), req.getDescription(), req.getDifficulty(), req.getCoverUrl()));
    }

    @PostMapping("/topics/{id}/modules")
    public ResponseEntity<TopicModule> addModule(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @Valid @RequestBody CreateModuleReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            svc.addModule(id, UUID.fromString(me.getUsername()),
                req.getTitle(), req.getDescription(), req.getOrder()));
    }

    @GetMapping("/topics/{id}/modules")
    public ResponseEntity<List<TopicModule>> modules(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getModules(id));
    }

    @PostMapping("/topics/{id}/follow")
    public ResponseEntity<MessageResponse> follow(@AuthenticationPrincipal UserDetails me, @PathVariable UUID id) {
        svc.followTopic(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Following topic"));
    }

    @DeleteMapping("/topics/{id}/follow")
    public ResponseEntity<MessageResponse> unfollow(@AuthenticationPrincipal UserDetails me, @PathVariable UUID id) {
        svc.unfollowTopic(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Unfollowed topic"));
    }

    @Data static class CreateTopicReq {
        @NotBlank @Size(max=150) String name;
        @Size(max=1000) String description;
        String difficulty; String coverUrl;
    }
    @Data static class CreateModuleReq {
        @NotBlank @Size(max=200) String title;
        @Size(max=1000) String description;
        int order = 0;
    }
}
