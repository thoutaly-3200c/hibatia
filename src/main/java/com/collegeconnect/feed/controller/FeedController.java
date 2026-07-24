package com.collegeconnect.feed.controller;
import com.collegeconnect.feed.entity.FeedItem; import com.collegeconnect.feed.service.FeedService;
import com.collegeconnect.user.dto.response.MessageResponse;
import lombok.RequiredArgsConstructor; import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.Map; import java.util.UUID;

@RestController @RequestMapping("/feed") @RequiredArgsConstructor
public class FeedController {
    private final FeedService svc;

    @GetMapping
    public ResponseEntity<Page<FeedItem>> general(@AuthenticationPrincipal UserDetails me,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getGeneralTimeline(UUID.fromString(me.getUsername()), page, size));
    }

    @GetMapping("/community/{communityId}")
    public ResponseEntity<Page<FeedItem>> community(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID communityId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getCommunityTimeline(UUID.fromString(me.getUsername()), communityId, page, size));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unread(@AuthenticationPrincipal UserDetails me) {
        long count = svc.getUnreadCount(UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(Map.of("unread", count));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<MessageResponse> markRead(@AuthenticationPrincipal UserDetails me, @PathVariable String id) {
        svc.markRead(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Marked as read"));
    }
}
