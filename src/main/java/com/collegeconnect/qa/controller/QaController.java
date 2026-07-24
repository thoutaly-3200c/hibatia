package com.collegeconnect.qa.controller;
import com.collegeconnect.qa.entity.*; import com.collegeconnect.qa.service.QaService;
import com.collegeconnect.user.dto.response.MessageResponse;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import lombok.*; import org.springframework.data.domain.Page;
import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.*; import java.util.UUID;

@RestController @RequestMapping("/qa") @RequiredArgsConstructor
public class QaController {
    private final QaService svc;

    @PostMapping("/questions")
    public ResponseEntity<Question> ask(@AuthenticationPrincipal UserDetails me,
            @Valid @RequestBody AskReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(svc.ask(
            UUID.fromString(me.getUsername()), req.getTitle(), req.getBody(),
            req.getCommunityId(), req.getContextType(), req.getContextId(), req.getTags()));
    }

    @GetMapping("/questions/{id}")
    public ResponseEntity<Question> get(@PathVariable UUID id) { return ResponseEntity.ok(svc.getById(id)); }

    @GetMapping("/questions/community/{communityId}")
    public ResponseEntity<Page<Question>> byCommunity(@PathVariable UUID communityId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getByCommunity(communityId, page, size));
    }

    @GetMapping("/questions/context/{type}/{contextId}")
    public ResponseEntity<Page<Question>> byContext(@PathVariable Question.ContextType type,
            @PathVariable UUID contextId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getByContext(type, contextId, page, size));
    }

    @PostMapping("/questions/{id}/answers")
    public ResponseEntity<Answer> answer(@AuthenticationPrincipal UserDetails me,
            @PathVariable UUID id, @Valid @RequestBody AnswerReq req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            svc.answer(id, UUID.fromString(me.getUsername()), req.getBody()));
    }

    @GetMapping("/questions/{id}/answers")
    public ResponseEntity<Page<Answer>> answers(@PathVariable UUID id,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ResponseEntity.ok(svc.getAnswers(id, page, size));
    }

    @PostMapping("/answers/{id}/accept")
    public ResponseEntity<MessageResponse> accept(@AuthenticationPrincipal UserDetails me, @PathVariable UUID id) {
        svc.acceptAnswer(id, UUID.fromString(me.getUsername()));
        return ResponseEntity.ok(new MessageResponse("Answer accepted"));
    }

    @PostMapping("/vote")
    public ResponseEntity<MessageResponse> vote(@AuthenticationPrincipal UserDetails me,
            @RequestParam QaVote.VoteTarget targetType, @RequestParam UUID targetId,
            @RequestParam QaVote.VoteType voteType) {
        svc.vote(UUID.fromString(me.getUsername()), targetType, targetId, voteType);
        return ResponseEntity.ok(new MessageResponse("Vote recorded"));
    }

    @Data static class AskReq {
        @NotBlank @Size(max=500) String title;
        @NotBlank String body; UUID communityId;
        Question.ContextType contextType; UUID contextId; Set<String> tags;
    }
    @Data static class AnswerReq { @NotBlank String body; }
}
