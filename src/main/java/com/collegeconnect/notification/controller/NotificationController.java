package com.collegeconnect.notification.controller;
import com.collegeconnect.notification.entity.Notification;
import com.collegeconnect.notification.service.NotificationService;
import com.collegeconnect.user.dto.response.MessageResponse;
import lombok.RequiredArgsConstructor; import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.Map; import java.util.UUID;

@RestController @RequestMapping("/notifications") @RequiredArgsConstructor
public class NotificationController {
    private final NotificationService svc;

    @GetMapping
    public ResponseEntity<Page<Notification>> list(@AuthenticationPrincipal UserDetails me,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getForUser(UUID.fromString(me.getUsername()), page, size));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String,Long>> unread(@AuthenticationPrincipal UserDetails me) {
        return ResponseEntity.ok(Map.of("unread", svc.getUnreadCount(UUID.fromString(me.getUsername()))));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<MessageResponse> markRead(@AuthenticationPrincipal UserDetails me, @PathVariable String id) {
        svc.markRead(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Marked as read"));
    }

    @PostMapping("/read-all")
    public ResponseEntity<MessageResponse> markAllRead(@AuthenticationPrincipal UserDetails me) {
        svc.markAllRead(UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("All notifications marked as read"));
    }

    @DeleteMapping
    public ResponseEntity<MessageResponse> deleteAll(@AuthenticationPrincipal UserDetails me) {
        svc.deleteAll(UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Notifications cleared"));
    }
}
