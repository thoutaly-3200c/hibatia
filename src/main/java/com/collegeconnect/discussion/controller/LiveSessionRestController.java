package com.collegeconnect.discussion.controller;

import com.collegeconnect.discussion.entity.*;
import com.collegeconnect.discussion.service.LiveSessionService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for Live Session management.
 *
 * Base path: /api/v1/live-sessions
 *
 * Real-time viewer events (viewer count, hand-raise) are pushed
 * over WebSocket → /topic/live.{sessionId}
 *
 * Streaming tokens (for Agora / Livekit) are fetched via REST
 * to avoid embedding them in the WebSocket handshake.
 */
@RestController
@RequestMapping("/live-sessions")
@RequiredArgsConstructor
public class LiveSessionRestController {

    private final LiveSessionService svc;

    // ── Schedule ──────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<LiveSession> schedule(
            @AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody ScheduleSessionRequest req) {
        LiveSession session = svc.schedule(
                uid(me), req.getTitle(), req.getDescription(), req.getThumbnailUrl(),
                req.getCommunityId(), req.getContextType(), req.getContextId(),
                req.getSessionType(), req.getScheduledAt(),
                req.getMaxViewers(), req.isPublic(), req.isHandRaiseEnabled());
        return ResponseEntity.status(HttpStatus.CREATED).body(session);
    }

    // ── Get session ───────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public ResponseEntity<LiveSession> get(@PathVariable UUID id) {
        return ResponseEntity.ok(svc.getById(id));
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @GetMapping("/live")
    public ResponseEntity<Page<LiveSession>> listLive(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.getLiveSessions(page, size));
    }

    @GetMapping("/community/{communityId}/scheduled")
    public ResponseEntity<Page<LiveSession>> scheduled(
            @PathVariable UUID communityId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(svc.getScheduled(communityId, page, size));
    }

    // ── Host controls ─────────────────────────────────────────────────────────

    @PostMapping("/{id}/start")
    public ResponseEntity<LiveSession> start(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(svc.start(id, uid(me)));
    }

    @PostMapping("/{id}/end")
    public ResponseEntity<LiveSession> end(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestParam(required = false) String recordingUrl) {
        return ResponseEntity.ok(svc.end(id, uid(me), recordingUrl));
    }

    @PostMapping("/{id}/participants/{userId}/promote")
    public ResponseEntity<MessageResponse> promote(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @PathVariable UUID userId) {
        svc.promoteToSpeaker(id, uid(me), userId);
        return ResponseEntity.ok(new MessageResponse("Participant promoted to speaker"));
    }

    @PostMapping("/{id}/participants/{userId}/mute")
    public ResponseEntity<MessageResponse> mute(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @PathVariable UUID userId) {
        svc.muteParticipant(id, uid(me), userId);
        return ResponseEntity.ok(new MessageResponse("Participant muted"));
    }

    // ── Viewer actions ────────────────────────────────────────────────────────

    @PostMapping("/{id}/join")
    public ResponseEntity<LiveSessionParticipant> join(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(svc.join(id, uid(me)));
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<MessageResponse> leave(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        svc.leave(id, uid(me));
        return ResponseEntity.ok(new MessageResponse("Left session"));
    }

    // ── Stream token ──────────────────────────────────────────────────────────

    /**
     * Fetch a short-lived token for the streaming provider.
     * Client calls this after joining, then uses the token to connect
     * to Agora / Livekit / Jitsi.
     */
    @GetMapping("/{id}/stream-token")
    public ResponseEntity<Map<String, String>> streamToken(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        String token = svc.generateStreamToken(id, uid(me));
        return ResponseEntity.ok(Map.of("token", token, "sessionId", id.toString()));
    }

    // ── Hand raise ────────────────────────────────────────────────────────────

    @PostMapping("/{id}/hand")
    public ResponseEntity<MessageResponse> raiseHand(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id,
            @RequestParam boolean raised) {
        svc.setHandRaised(id, uid(me), raised);
        return ResponseEntity.ok(new MessageResponse(raised ? "Hand raised" : "Hand lowered"));
    }

    @GetMapping("/{id}/hands")
    public ResponseEntity<List<LiveSessionParticipant>> raisedHands(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id) {
        return ResponseEntity.ok(svc.getRaisedHands(id, uid(me)));
    }

    // ── Participants ──────────────────────────────────────────────────────────

    @GetMapping("/{id}/participants")
    public ResponseEntity<Page<LiveSessionParticipant>> participants(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(svc.getActiveParticipants(id, page, size));
    }

    // ── Inner DTOs ────────────────────────────────────────────────────────────
    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    static class ScheduleSessionRequest {
        @NotBlank @Size(min = 2, max = 200) private String title;
        @Size(max = 2000)                   private String description;
        private String                      thumbnailUrl;
        private UUID                        communityId;
        private Chatroom.ChatContext        contextType;
        private UUID                        contextId;
        @NotNull
        private LiveSession.SessionType     sessionType;
        private Instant                     scheduledAt;
        private Integer                     maxViewers;
        @Builder.Default private boolean    isPublic          = true;
        @Builder.Default private boolean    handRaiseEnabled  = true;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private UUID uid(UserDetails me) {
        return UUID.fromString(me.getUsername());
    }
}
