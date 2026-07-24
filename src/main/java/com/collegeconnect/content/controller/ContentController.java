package com.collegeconnect.content.controller;

import com.collegeconnect.content.entity.Article;
import com.collegeconnect.content.entity.Post;
import com.collegeconnect.content.service.ArticleService;
import com.collegeconnect.content.service.PostService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.UUID;

// ─────────────────────────────────────────────────────────────────────────────
//  Post Controller
// ─────────────────────────────────────────────────────────────────────────────
@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
class PostController {

    private final PostService svc;

    @PostMapping
    public ResponseEntity<Post> create(
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody PostRequest req) {
        UUID uid = UUID.fromString(me.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(svc.create(uid, req.getContent(), req.getCommunityId(),
                        req.getContextType(), req.getContextId(), req.getTags()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Post> get(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Post> update(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestBody PostRequest req) {
        return ResponseEntity.ok(svc.update(id, UUID.fromString(me.getUsername()),
                req.getContent(), req.getTags()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> delete(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        svc.delete(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Post deleted"));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<Page<Post>> byCommunity(
            @PathVariable UUID communityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.getByCommunity(communityId, page, size));
    }

    @GetMapping("/context/{type}/{contextId}")
    public ResponseEntity<Page<Post>> byContext(
            @PathVariable Post.ContextType type,
            @PathVariable UUID contextId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.getByContext(type, contextId, page, size));
    }

    @Data static class PostRequest {
        @NotBlank @Size(max = 5000) String content;
        UUID communityId;
        Post.ContextType contextType;
        UUID contextId;
        Set<String> tags;
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Article Controller
// ─────────────────────────────────────────────────────────────────────────────
@RestController
@RequestMapping("/articles")
@RequiredArgsConstructor
class ArticleController {

    private final ArticleService svc;

    @PostMapping
    public ResponseEntity<Article> create(
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody ArticleRequest req) {
        UUID uid = UUID.fromString(me.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(svc.create(uid, req.getTitle(), req.getBody(), req.getCoverImageUrl(),
                        req.getCommunityId(), req.getContextType(), req.getContextId(),
                        req.getTags(), req.isPublish()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Article> get(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Article> update(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestBody ArticleRequest req) {
        return ResponseEntity.ok(svc.update(id, UUID.fromString(me.getUsername()),
                req.getTitle(), req.getBody(), req.getCoverImageUrl(), req.getTags()));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<Article> publish(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(svc.publish(id, UUID.fromString(me.getUsername())));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<Page<Article>> byCommunity(
            @PathVariable UUID communityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.getByCommunity(communityId, page, size));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<Article>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.search(q, page, size));
    }

    @Data static class ArticleRequest {
        @NotBlank @Size(max = 255) String title;
        @NotBlank String body;
        String coverImageUrl;
        UUID communityId;
        Post.ContextType contextType;
        UUID contextId;
        Set<String> tags;
        boolean publish;
    }
}
