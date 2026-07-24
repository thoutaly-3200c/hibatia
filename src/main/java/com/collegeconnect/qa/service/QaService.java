package com.collegeconnect.qa.service;

import com.collegeconnect.qa.entity.*;
import com.collegeconnect.qa.repository.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class QaService {

    private final QuestionRepository questionRepo;
    private final AnswerRepository   answerRepo;
    private final VoteRepository     voteRepo;
    private final UserRepository     userRepo;

    // ── Ask Question ──────────────────────────────────────────────────────────
    @Transactional
    public Question ask(UUID authorId, String title, String body, UUID communityId,
                        Question.ContextType contextType, UUID contextId, Set<String> tags) {
        User author = findUser(authorId);
        return questionRepo.save(Question.builder()
                .author(author).title(title).body(body).communityId(communityId)
                .contextType(contextType != null ? contextType : Question.ContextType.GENERAL)
                .contextId(contextId)
                .tags(tags != null ? tags : Set.of())
                .build());
    }

    // ── Answer Question ───────────────────────────────────────────────────────
    @Transactional
    public Answer answer(UUID questionId, UUID authorId, String body) {
        Question question = findQuestion(questionId);
        if (question.getIsClosed()) throw new BadRequestException("This question is closed");
        User author = findUser(authorId);
        Answer ans = answerRepo.save(Answer.builder()
                .question(question).author(author).body(body).build());
        questionRepo.updateAnswerCount(questionId, 1);
        return ans;
    }

    // ── Accept Answer ─────────────────────────────────────────────────────────
    @Transactional
    public void acceptAnswer(UUID answerId, UUID questionOwnerId) {
        Answer answer = findAnswer(answerId);
        Question q = answer.getQuestion();
        if (!q.getAuthor().getId().equals(questionOwnerId))
            throw new ForbiddenException("Only the question author can accept an answer");

        // Unaccept any previous accepted answer
        if (q.getAcceptedAnswerId() != null) {
            answerRepo.findById(q.getAcceptedAnswerId()).ifPresent(prev -> {
                prev.setIsAccepted(false);
                answerRepo.save(prev);
            });
        }

        answer.setIsAccepted(true);
        answerRepo.save(answer);
        q.setAcceptedAnswerId(answerId);
        q.setIsAnswered(true);
        questionRepo.save(q);

        // Award reputation to answer author (+15)
        userRepo.incrementReputation(answer.getAuthor().getId(), 15);
        log.info("Answer {} accepted, reputation +15 to user {}", answerId, answer.getAuthor().getId());
    }

    // ── Vote ──────────────────────────────────────────────────────────────────
    @Transactional
    public void vote(UUID userId, QaVote.VoteTarget targetType, UUID targetId, QaVote.VoteType voteType) {
        User user = findUser(userId);

        // Toggle: if same vote exists, remove it
        voteRepo.findByUserIdAndTargetTypeAndTargetId(userId, targetType, targetId).ifPresent(existing -> {
            long delta = existing.getVoteType() == QaVote.VoteType.UP ? -1 : 1;
            applyVoteDelta(targetType, targetId, delta);
            voteRepo.delete(existing);
        });

        // Record new vote
        QaVote vote = QaVote.builder()
                .user(user).targetType(targetType).targetId(targetId).voteType(voteType).build();
        voteRepo.save(vote);

        long delta = voteType == QaVote.VoteType.UP ? 1 : -1;
        applyVoteDelta(targetType, targetId, delta);

        // Reputation: +10 for upvoted answer, -2 for downvoted answer
        if (targetType == QaVote.VoteTarget.ANSWER) {
            answerRepo.findById(targetId).ifPresent(a ->
                userRepo.incrementReputation(a.getAuthor().getId(), voteType == QaVote.VoteType.UP ? 10 : -2));
        }
    }

    // ── Queries ───────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public Page<Question> getByCommunity(UUID communityId, int page, int size) {
        return questionRepo.findByCommunityIdAndIsDeletedFalseOrderByCreatedAtDesc(
                communityId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Question> getByContext(Question.ContextType type, UUID contextId, int page, int size) {
        return questionRepo.findByContextTypeAndContextIdAndIsDeletedFalse(
                type, contextId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Question getById(UUID id) {
        Question q = findQuestion(id);
        questionRepo.incrementViews(id);
        return q;
    }

    @Transactional(readOnly = true)
    public Page<Answer> getAnswers(UUID questionId, int page, int size) {
        return answerRepo.findByQuestionIdAndIsDeletedFalseOrderByIsAcceptedDescVoteScoreDesc(
                questionId, PageRequest.of(page, size));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private void applyVoteDelta(QaVote.VoteTarget type, UUID id, long delta) {
        if (type == QaVote.VoteTarget.QUESTION) questionRepo.updateVoteScore(id, delta);
        else                                     answerRepo.updateVoteScore(id, delta);
    }

    private Question findQuestion(UUID id) {
        return questionRepo.findById(id).filter(q -> !q.getIsDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
    }

    private Answer findAnswer(UUID id) {
        return answerRepo.findById(id).filter(a -> !a.getIsDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Answer not found"));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
