package com.collegeconnect.discussion.controller;

import com.collegeconnect.discussion.entity.*;
import com.collegeconnect.discussion.service.DebateService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/live-sessions/{sessionId}/debate")
@RequiredArgsConstructor
public class DebateRestController {

    private final DebateService debateService;

    @PostMapping("/settings")
    public ResponseEntity<DebateSession> settings(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody DebateSettingsRequest req) {
        DebateSession updated = debateService.updateSettings(
                sessionId, uid(me),
                req.getScoringMethod(),
                req.getAudienceVotingEnabled(),
                req.getReactionsEnabled(),
                req.getQuestionsEnabled());
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/teams")
    public ResponseEntity<List<DebateTeam>> teams(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody TeamsRequest req) {
        return ResponseEntity.ok(debateService.setTeams(sessionId, uid(me), req.getTeams()));
    }

    @PostMapping("/debaters")
    public ResponseEntity<DebateDebater> addDebater(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody DebaterRequest req) {
        return ResponseEntity.ok(
                debateService.addDebater(sessionId, uid(me), req.getUserId(), req.getTeamCode()));
    }

    @DeleteMapping("/debaters/{userId}")
    public ResponseEntity<MessageResponse> removeDebater(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID userId) {
        debateService.removeDebater(sessionId, uid(me), userId);
        return ResponseEntity.ok(new MessageResponse("Debater removed"));
    }

    @PostMapping("/judges")
    public ResponseEntity<DebateJudge> addJudge(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody JudgeRequest req) {
        return ResponseEntity.ok(
                debateService.addJudge(sessionId, uid(me), req.getUserId(), req.getScoringMethod()));
    }

    @DeleteMapping("/judges/{userId}")
    public ResponseEntity<MessageResponse> removeJudge(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID userId) {
        debateService.removeJudge(sessionId, uid(me), userId);
        return ResponseEntity.ok(new MessageResponse("Judge removed"));
    }

    @PostMapping("/invites")
    public ResponseEntity<DebateInvite> invite(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody InviteRequest req) {
        return ResponseEntity.ok(
                debateService.invite(sessionId, uid(me), req.getUserId(), req.getRole()));
    }

    @PostMapping("/rounds")
    public ResponseEntity<List<DebateRound>> rounds(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody RoundsRequest req) {
        return ResponseEntity.ok(debateService.setRounds(sessionId, uid(me), req.getRounds()));
    }

    @PostMapping("/start")
    public ResponseEntity<MessageResponse> start(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId) {
        debateService.onSessionStarted(sessionId, uid(me));
        return ResponseEntity.ok(new MessageResponse("Debate started"));
    }

    @PostMapping("/pause")
    public ResponseEntity<MessageResponse> pause(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId) {
        debateService.pauseDebate(sessionId, uid(me));
        return ResponseEntity.ok(new MessageResponse("Debate paused"));
    }

    @PostMapping("/resume")
    public ResponseEntity<MessageResponse> resume(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId) {
        debateService.resumeDebate(sessionId, uid(me));
        return ResponseEntity.ok(new MessageResponse("Debate resumed"));
    }

    @PostMapping("/rounds/{roundId}/start")
    public ResponseEntity<DebateRound> startRound(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID roundId) {
        return ResponseEntity.ok(debateService.startRound(sessionId, uid(me), roundId));
    }

    @PostMapping("/rounds/{roundId}/end")
    public ResponseEntity<DebateRound> endRound(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID roundId) {
        return ResponseEntity.ok(debateService.endRound(sessionId, uid(me), roundId));
    }

    @PostMapping("/turns/{turnId}/start")
    public ResponseEntity<DebateTurn> startTurn(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID turnId) {
        return ResponseEntity.ok(debateService.startTurn(sessionId, uid(me), turnId));
    }

    @PostMapping("/turns/{turnId}/end")
    public ResponseEntity<DebateTurn> endTurn(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID turnId) {
        return ResponseEntity.ok(debateService.endTurn(sessionId, uid(me), turnId));
    }

    @PostMapping("/turns/{turnId}/interrupt")
    public ResponseEntity<DebateTurn> interrupt(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID turnId) {
        return ResponseEntity.ok(debateService.interruptTurn(sessionId, uid(me), turnId));
    }

    @PostMapping("/turns/{turnId}/extend")
    public ResponseEntity<DebateTurn> extend(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @PathVariable UUID turnId,
            @RequestParam int seconds) {
        return ResponseEntity.ok(debateService.extendTurn(sessionId, uid(me), turnId, seconds));
    }

    @PostMapping("/disqualify")
    public ResponseEntity<MessageResponse> disqualify(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody DisqualifyRequest req) {
        debateService.disqualifyDebater(sessionId, uid(me), req.getUserId());
        return ResponseEntity.ok(new MessageResponse("Debater disqualified"));
    }

    @PostMapping("/vote")
    public ResponseEntity<DebateVote> vote(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody VoteRequest req) {
        return ResponseEntity.ok(
                debateService.vote(sessionId, uid(me), req.getTeamCode()));
    }

    @PostMapping("/score")
    public ResponseEntity<DebateScore> score(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId,
            @Valid @RequestBody ScoreRequest req) {
        return ResponseEntity.ok(
                debateService.score(sessionId, uid(me), req.getTeamCode(), req.getScore(), req.getNotes()));
    }

    @GetMapping("/results")
    public ResponseEntity<Map<String, Object>> results(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId) {
        return ResponseEntity.ok(debateService.calculateResults(sessionId));
    }

    @PostMapping("/results/announce")
    public ResponseEntity<MessageResponse> announceResults(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId) {
        debateService.announceResults(sessionId, uid(me));
        return ResponseEntity.ok(new MessageResponse("Results announced"));
    }

    @PostMapping("/emergency-end")
    public ResponseEntity<MessageResponse> emergencyEnd(
            @AuthenticationPrincipal UserDetails me,
            @PathVariable UUID sessionId) {
        debateService.emergencyEnd(sessionId, uid(me));
        return ResponseEntity.ok(new MessageResponse("Debate aborted"));
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class DebateSettingsRequest {
        private DebateSession.ScoringMethod scoringMethod;
        private Boolean audienceVotingEnabled;
        private Boolean reactionsEnabled;
        private Boolean questionsEnabled;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class TeamsRequest {
        @NotNull
        private List<DebateService.TeamSpec> teams;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class DebaterRequest {
        @NotNull private UUID userId;
        @NotNull private DebateTeam.TeamCode teamCode;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class JudgeRequest {
        @NotNull private UUID userId;
        private String scoringMethod;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class InviteRequest {
        @NotNull private UUID userId;
        @NotNull private DebateInvite.InviteRole role;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class RoundsRequest {
        @NotNull
        private List<DebateService.RoundSpec> rounds;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class DisqualifyRequest {
        @NotNull private UUID userId;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class VoteRequest {
        @NotNull private DebateTeam.TeamCode teamCode;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    static class ScoreRequest {
        @NotNull private DebateTeam.TeamCode teamCode;
        @NotNull private Integer score;
        private String notes;
    }

    private UUID uid(UserDetails me) {
        return UUID.fromString(me.getUsername());
    }
}
