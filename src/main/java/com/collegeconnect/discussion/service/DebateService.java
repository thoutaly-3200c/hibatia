package com.collegeconnect.discussion.service;

import com.collegeconnect.discussion.dto.WsPayloads;
import com.collegeconnect.discussion.entity.*;
import com.collegeconnect.discussion.repository.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.BadRequestException;
import com.collegeconnect.user.exception.ForbiddenException;
import com.collegeconnect.user.exception.ResourceNotFoundException;
import com.collegeconnect.user.repository.UserRepository;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DebateService {

    private final LiveSessionRepository      sessionRepo;
    private final LiveSessionParticipantRepository participantRepo;
    private final DebateSessionRepository    debateSessionRepo;
    private final DebateTeamRepository       teamRepo;
    private final DebateDebaterRepository    debaterRepo;
    private final DebateJudgeRepository      judgeRepo;
    private final DebateRoundRepository      roundRepo;
    private final DebateTurnRepository       turnRepo;
    private final DebateVoteRepository       voteRepo;
    private final DebateScoreRepository      scoreRepo;
    private final DebateInviteRepository     inviteRepo;
    private final UserRepository             userRepo;
    private final RedisPubSubService         pubSub;

    @Transactional
    public DebateSession updateSettings(UUID sessionId, UUID hostId,
                                        DebateSession.ScoringMethod scoringMethod,
                                        Boolean audienceVotingEnabled,
                                        Boolean reactionsEnabled,
                                        Boolean questionsEnabled) {
        LiveSession session = requireDebateSession(sessionId);
        requireHost(session, hostId);
        DebateSession debate = getOrCreateDebate(session);
        if (scoringMethod != null) debate.setScoringMethod(scoringMethod);
        if (audienceVotingEnabled != null) debate.setAudienceVotingEnabled(audienceVotingEnabled);
        if (reactionsEnabled != null) debate.setReactionsEnabled(reactionsEnabled);
        if (questionsEnabled != null) debate.setQuestionsEnabled(questionsEnabled);
        return debateSessionRepo.save(debate);
    }

    @Transactional
    public List<DebateTeam> setTeams(UUID sessionId, UUID hostId, List<TeamSpec> teams) {
        LiveSession session = requireDebateSession(sessionId);
        requireHost(session, hostId);
        if (teams == null || teams.isEmpty()) throw new BadRequestException("Teams required");
        if (teams.size() > 2) throw new BadRequestException("Only two teams are supported");
        teamRepo.deleteBySessionId(sessionId);
        List<DebateTeam> saved = new ArrayList<>();
        for (TeamSpec t : teams) {
            if (t.teamCode == null || t.name == null || t.name.isBlank()) {
                throw new BadRequestException("Team code and name are required");
            }
            DebateTeam team = DebateTeam.builder()
                    .session(session)
                    .teamCode(t.teamCode)
                    .name(t.name)
                    .build();
            saved.add(teamRepo.save(team));
        }

        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateTeamsEvent.builder()
                .sessionId(sessionId)
                .teams(saved.stream()
                        .map(t -> WsPayloads.DebateTeamInfo.builder()
                                .teamCode(t.getTeamCode().name())
                                .name(t.getName())
                                .build())
                        .toList())
                .timestamp(Instant.now())
                .build());
        return saved;
    }

    @Transactional
    public DebateDebater addDebater(UUID sessionId, UUID actorId, UUID userId, DebateTeam.TeamCode teamCode) {
        LiveSession session = requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        User user = findUser(userId);
        DebateDebater debater = debaterRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseGet(() -> DebateDebater.builder()
                        .session(session)
                        .user(user)
                        .teamCode(teamCode)
                        .build());
        debater.setTeamCode(teamCode);
        DebateDebater saved = debaterRepo.save(debater);
        upsertParticipantRole(session, user, LiveSessionParticipant.ParticipantRole.DEBATER);

        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateParticipantEvent.builder()
                .sessionId(sessionId)
                .userId(userId)
                .role("DEBATER")
                .action("ADDED")
                .teamCode(teamCode.name())
                .timestamp(Instant.now())
                .build());
        return saved;
    }

    @Transactional
    public void removeDebater(UUID sessionId, UUID actorId, UUID userId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        debaterRepo.deleteBySessionIdAndUserId(sessionId, userId);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateParticipantEvent.builder()
                .sessionId(sessionId)
                .userId(userId)
                .role("DEBATER")
                .action("REMOVED")
                .timestamp(Instant.now())
                .build());
    }

    @Transactional
    public DebateJudge addJudge(UUID sessionId, UUID actorId, UUID userId, String scoringMethod) {
        LiveSession session = requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        User user = findUser(userId);
        DebateJudge judge = judgeRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseGet(() -> DebateJudge.builder()
                        .session(session)
                        .user(user)
                        .build());
        judge.setScoringMethod(scoringMethod);
        DebateJudge saved = judgeRepo.save(judge);
        upsertParticipantRole(session, user, LiveSessionParticipant.ParticipantRole.JUDGE);

        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateParticipantEvent.builder()
                .sessionId(sessionId)
                .userId(userId)
                .role("JUDGE")
                .action("ADDED")
                .timestamp(Instant.now())
                .build());
        return saved;
    }

    @Transactional
    public void removeJudge(UUID sessionId, UUID actorId, UUID userId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        judgeRepo.deleteBySessionIdAndUserId(sessionId, userId);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateParticipantEvent.builder()
                .sessionId(sessionId)
                .userId(userId)
                .role("JUDGE")
                .action("REMOVED")
                .timestamp(Instant.now())
                .build());
    }

    @Transactional
    public DebateInvite invite(UUID sessionId, UUID actorId, UUID userId, DebateInvite.InviteRole role) {
        LiveSession session = requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        User user = findUser(userId);
        DebateInvite invite = inviteRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseGet(() -> DebateInvite.builder()
                        .session(session)
                        .user(user)
                        .role(role)
                        .build());
        invite.setRole(role);
        return inviteRepo.save(invite);
    }

    @Transactional
    public List<DebateRound> setRounds(UUID sessionId, UUID actorId, List<RoundSpec> rounds) {
        LiveSession session = requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        if (rounds == null || rounds.isEmpty()) throw new BadRequestException("Rounds required");
        roundRepo.deleteBySessionId(sessionId);
        turnRepo.deleteBySessionId(sessionId);

        List<DebateRound> savedRounds = new ArrayList<>();
        for (RoundSpec r : rounds) {
            if (r.roundType == null || r.sequence == null) {
                throw new BadRequestException("Round type and sequence are required");
            }
            DebateRound round = DebateRound.builder()
                    .session(session)
                    .roundType(r.roundType)
                    .sequence(r.sequence)
                    .durationSeconds(r.durationSeconds)
                    .status(DebateRound.RoundStatus.PENDING)
                    .build();
            DebateRound savedRound = roundRepo.save(round);
            savedRounds.add(savedRound);

            List<TurnSpec> turns = r.turns == null ? List.of() : r.turns;
            int idx = 1;
            for (TurnSpec t : turns) {
                User speaker = findUser(t.userId);
                if (!debaterRepo.existsBySessionIdAndUserId(sessionId, speaker.getId())) {
                    throw new BadRequestException("Turn speaker is not a debater");
                }
                DebateTurn turn = DebateTurn.builder()
                        .session(session)
                        .round(savedRound)
                        .user(speaker)
                        .teamCode(t.teamCode)
                        .orderIndex(idx++)
                        .build();
                turnRepo.save(turn);
            }
        }
        return savedRounds;
    }

    @Transactional
    public void onSessionStarted(UUID sessionId, UUID hostId) {
        LiveSession session = requireDebateSession(sessionId);
        requireHost(session, hostId);
        DebateSession debate = getOrCreateDebate(session);
        debate.setStatus(DebateSession.DebateStatus.LIVE);
        debate.setStartedAt(Instant.now());
        debateSessionRepo.save(debate);

        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateEvent.builder()
                .sessionId(sessionId)
                .eventType("DEBATE_STARTED")
                .timestamp(Instant.now())
                .build());

        announceTeams(sessionId);

        roundRepo.findFirstBySessionIdAndStatusOrderBySequenceAsc(sessionId, DebateRound.RoundStatus.PENDING)
                .ifPresent(r -> startRound(sessionId, hostId, r.getId()));
    }

    @Transactional
    public void onSessionEnded(UUID sessionId, UUID hostId) {
        LiveSession session = requireDebateSession(sessionId);
        requireHost(session, hostId);
        DebateSession debate = getOrCreateDebate(session);
        if (debate.getStatus() != DebateSession.DebateStatus.ENDED) {
            debate.setStatus(DebateSession.DebateStatus.ENDED);
            debate.setEndedAt(Instant.now());
            debateSessionRepo.save(debate);
        }
    }

    @Transactional
    public DebateRound startRound(UUID sessionId, UUID actorId, UUID roundId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateRound round = roundRepo.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Round not found"));
        if (!round.getSession().getId().equals(sessionId)) {
            throw new BadRequestException("Round does not belong to session");
        }
        round.setStatus(DebateRound.RoundStatus.ACTIVE);
        round.setStartedAt(Instant.now());
        DebateRound saved = roundRepo.save(round);

        debateSessionRepo.findById(sessionId).ifPresent(d -> {
            d.setCurrentRoundId(roundId);
            d.setStatus(DebateSession.DebateStatus.LIVE);
            debateSessionRepo.save(d);
        });

        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateRoundEvent.builder()
                .sessionId(sessionId)
                .roundId(roundId)
                .roundType(round.getRoundType().name())
                .status(round.getStatus().name())
                .sequence(round.getSequence())
                .durationSeconds(round.getDurationSeconds())
                .timestamp(Instant.now())
                .build());

        turnRepo.findFirstByRoundIdAndStatusOrderByOrderIndexAsc(roundId, DebateTurn.TurnStatus.PENDING)
                .ifPresent(t -> startTurn(sessionId, actorId, t.getId()));
        return saved;
    }

    @Transactional
    public DebateRound endRound(UUID sessionId, UUID actorId, UUID roundId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateRound round = roundRepo.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Round not found"));
        if (!round.getSession().getId().equals(sessionId)) {
            throw new BadRequestException("Round does not belong to session");
        }
        round.setStatus(DebateRound.RoundStatus.COMPLETED);
        round.setEndedAt(Instant.now());
        DebateRound saved = roundRepo.save(round);

        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateRoundEvent.builder()
                .sessionId(sessionId)
                .roundId(roundId)
                .roundType(round.getRoundType().name())
                .status(round.getStatus().name())
                .sequence(round.getSequence())
                .durationSeconds(round.getDurationSeconds())
                .timestamp(Instant.now())
                .build());
        return saved;
    }

    @Transactional
    public DebateTurn startTurn(UUID sessionId, UUID actorId, UUID turnId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateTurn turn = turnRepo.findById(turnId)
                .orElseThrow(() -> new ResourceNotFoundException("Turn not found"));
        if (!turn.getSession().getId().equals(sessionId)) {
            throw new BadRequestException("Turn does not belong to session");
        }
        turn.setStatus(DebateTurn.TurnStatus.ACTIVE);
        turn.setStartedAt(Instant.now());
        DebateTurn saved = turnRepo.save(turn);
        publishTurnEvent(sessionId, saved);
        return saved;
    }

    @Transactional
    public DebateTurn endTurn(UUID sessionId, UUID actorId, UUID turnId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateTurn turn = turnRepo.findById(turnId)
                .orElseThrow(() -> new ResourceNotFoundException("Turn not found"));
        if (!turn.getSession().getId().equals(sessionId)) {
            throw new BadRequestException("Turn does not belong to session");
        }
        turn.setStatus(DebateTurn.TurnStatus.COMPLETED);
        turn.setEndedAt(Instant.now());
        DebateTurn saved = turnRepo.save(turn);
        publishTurnEvent(sessionId, saved);
        return saved;
    }

    @Transactional
    public DebateTurn interruptTurn(UUID sessionId, UUID actorId, UUID turnId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateTurn turn = turnRepo.findById(turnId)
                .orElseThrow(() -> new ResourceNotFoundException("Turn not found"));
        if (!turn.getSession().getId().equals(sessionId)) {
            throw new BadRequestException("Turn does not belong to session");
        }
        turn.setStatus(DebateTurn.TurnStatus.INTERRUPTED);
        turn.setEndedAt(Instant.now());
        DebateTurn saved = turnRepo.save(turn);
        publishTurnEvent(sessionId, saved);
        return saved;
    }

    @Transactional
    public DebateTurn extendTurn(UUID sessionId, UUID actorId, UUID turnId, int seconds) {
        requireDebateSession(sessionId);
        requireHost(sessionRepo.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found")), actorId);
        if (seconds <= 0) throw new BadRequestException("Extension seconds must be positive");
        DebateTurn turn = turnRepo.findById(turnId)
                .orElseThrow(() -> new ResourceNotFoundException("Turn not found"));
        if (!turn.getSession().getId().equals(sessionId)) {
            throw new BadRequestException("Turn does not belong to session");
        }
        turn.setExtendedSeconds(turn.getExtendedSeconds() + seconds);
        DebateTurn saved = turnRepo.save(turn);
        publishTurnEvent(sessionId, saved);
        return saved;
    }

    @Transactional
    public void pauseDebate(UUID sessionId, UUID actorId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateSession debate = debateSessionRepo.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Debate session not found"));
        debate.setStatus(DebateSession.DebateStatus.PAUSED);
        debateSessionRepo.save(debate);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateEvent.builder()
                .sessionId(sessionId)
                .eventType("DEBATE_PAUSED")
                .timestamp(Instant.now())
                .build());
    }

    @Transactional
    public void resumeDebate(UUID sessionId, UUID actorId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateSession debate = debateSessionRepo.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Debate session not found"));
        debate.setStatus(DebateSession.DebateStatus.LIVE);
        debateSessionRepo.save(debate);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateEvent.builder()
                .sessionId(sessionId)
                .eventType("DEBATE_RESUMED")
                .timestamp(Instant.now())
                .build());
    }

    @Transactional
    public void disqualifyDebater(UUID sessionId, UUID actorId, UUID userId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        DebateDebater debater = debaterRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Debater not found"));
        debater.setIsDisqualified(true);
        debater.setDisqualifiedAt(Instant.now());
        debaterRepo.save(debater);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateParticipantEvent.builder()
                .sessionId(sessionId)
                .userId(userId)
                .role("DEBATER")
                .action("DISQUALIFIED")
                .timestamp(Instant.now())
                .build());
    }

    @Transactional
    public DebateVote vote(UUID sessionId, UUID userId, DebateTeam.TeamCode teamCode) {
        LiveSession session = requireDebateSession(sessionId);
        DebateSession debate = getOrCreateDebate(session);
        if (!debate.getAudienceVotingEnabled()) throw new BadRequestException("Voting disabled");
        User user = findUser(userId);
        DebateVote vote = voteRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseGet(() -> DebateVote.builder()
                        .session(session)
                        .user(user)
                        .build());
        vote.setTeamCode(teamCode);
        DebateVote saved = voteRepo.save(vote);
        publishVoteCounts(sessionId);
        return saved;
    }

    @Transactional
    public DebateScore score(UUID sessionId, UUID judgeId, DebateTeam.TeamCode teamCode, int score, String notes) {
        requireDebateSession(sessionId);
        if (!judgeRepo.existsBySessionIdAndUserId(sessionId, judgeId)) {
            throw new ForbiddenException("Only judges can score");
        }
        if (score < 0) throw new BadRequestException("Score must be >= 0");
        DebateScore record = scoreRepo.findBySessionIdAndJudgeIdAndTeamCode(sessionId, judgeId, teamCode)
                .orElseGet(() -> DebateScore.builder()
                        .session(sessionRepo.getReferenceById(sessionId))
                        .judge(userRepo.getReferenceById(judgeId))
                        .teamCode(teamCode)
                        .build());
        record.setScore(score);
        record.setNotes(notes);
        return scoreRepo.save(record);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> calculateResults(UUID sessionId) {
        LiveSession session = requireDebateSession(sessionId);
        DebateSession debate = getOrCreateDebate(session);

        long teamAScore = 0;
        long teamBScore = 0;

        if (debate.getScoringMethod() != DebateSession.ScoringMethod.AUDIENCE_ONLY) {
            for (Object[] row : scoreRepo.sumScoresByTeam(sessionId)) {
                DebateTeam.TeamCode code = (DebateTeam.TeamCode) row[0];
                long sum = row[1] == null ? 0 : ((Number) row[1]).longValue();
                if (code == DebateTeam.TeamCode.A) teamAScore += sum;
                if (code == DebateTeam.TeamCode.B) teamBScore += sum;
            }
        }

        if (debate.getScoringMethod() != DebateSession.ScoringMethod.JUDGE_ONLY) {
            for (Object[] row : voteRepo.countVotesByTeam(sessionId)) {
                DebateTeam.TeamCode code = (DebateTeam.TeamCode) row[0];
                long count = row[1] == null ? 0 : ((Number) row[1]).longValue();
                if (code == DebateTeam.TeamCode.A) teamAScore += count;
                if (code == DebateTeam.TeamCode.B) teamBScore += count;
            }
        }

        String winner = teamAScore == teamBScore ? "TIE" : (teamAScore > teamBScore ? "A" : "B");
        Map<String, Object> result = new HashMap<>();
        result.put("teamAScore", teamAScore);
        result.put("teamBScore", teamBScore);
        result.put("winner", winner);
        return result;
    }

    @Transactional
    public void announceResults(UUID sessionId, UUID actorId) {
        requireDebateSession(sessionId);
        requireHostOrModerator(sessionId, actorId);
        Map<String, Object> results = calculateResults(sessionId);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateResultEvent.builder()
                .sessionId(sessionId)
                .winningTeam((String) results.get("winner"))
                .teamAScore((long) results.get("teamAScore"))
                .teamBScore((long) results.get("teamBScore"))
                .timestamp(Instant.now())
                .build());
    }

    @Transactional
    public void emergencyEnd(UUID sessionId, UUID actorId) {
        requireDebateSession(sessionId);
        requireHost(sessionRepo.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found")), actorId);
        DebateSession debate = getOrCreateDebate(sessionRepo.getReferenceById(sessionId));
        debate.setStatus(DebateSession.DebateStatus.ABORTED);
        debate.setEndedAt(Instant.now());
        debateSessionRepo.save(debate);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateEvent.builder()
                .sessionId(sessionId)
                .eventType("DEBATE_ABORTED")
                .timestamp(Instant.now())
                .build());
    }

    public void announceTeams(UUID sessionId) {
        List<DebateTeam> teams = teamRepo.findBySessionId(sessionId);
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateTeamsEvent.builder()
                .sessionId(sessionId)
                .teams(teams.stream()
                        .map(t -> WsPayloads.DebateTeamInfo.builder()
                                .teamCode(t.getTeamCode().name())
                                .name(t.getName())
                                .build())
                        .toList())
                .timestamp(Instant.now())
                .build());
    }

    private void publishTurnEvent(UUID sessionId, DebateTurn turn) {
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateTurnEvent.builder()
                .sessionId(sessionId)
                .roundId(turn.getRound().getId())
                .turnId(turn.getId())
                .speakerId(turn.getUser().getId())
                .teamCode(turn.getTeamCode() == null ? null : turn.getTeamCode().name())
                .status(turn.getStatus().name())
                .orderIndex(turn.getOrderIndex())
                .extendedSeconds(turn.getExtendedSeconds())
                .timestamp(Instant.now())
                .build());
    }

    private void publishVoteCounts(UUID sessionId) {
        long teamA = 0;
        long teamB = 0;
        for (Object[] row : voteRepo.countVotesByTeam(sessionId)) {
            DebateTeam.TeamCode code = (DebateTeam.TeamCode) row[0];
            long count = row[1] == null ? 0 : ((Number) row[1]).longValue();
            if (code == DebateTeam.TeamCode.A) teamA = count;
            if (code == DebateTeam.TeamCode.B) teamB = count;
        }
        pubSub.publishLiveEvent(sessionId, WsPayloads.DebateVoteEvent.builder()
                .sessionId(sessionId)
                .teamAVotes(teamA)
                .teamBVotes(teamB)
                .timestamp(Instant.now())
                .build());
    }

    private LiveSession requireDebateSession(UUID sessionId) {
        LiveSession session = sessionRepo.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Live session not found"));
        if (session.getSessionType() != LiveSession.SessionType.DEBATE) {
            throw new BadRequestException("Session is not a debate");
        }
        return session;
    }

    private DebateSession getOrCreateDebate(LiveSession session) {
        return debateSessionRepo.findById(session.getId())
                .orElseGet(() -> debateSessionRepo.save(DebateSession.builder()
                        .session(session)
                        .build()));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void requireHost(LiveSession session, UUID userId) {
        if (!session.getHost().getId().equals(userId)) {
            throw new ForbiddenException("Only the session host can perform this action");
        }
    }

    private void requireHostOrModerator(UUID sessionId, UUID userId) {
        LiveSessionParticipant p = participantRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ForbiddenException("Not a participant"));
        if (p.getRole() != LiveSessionParticipant.ParticipantRole.HOST
                && p.getRole() != LiveSessionParticipant.ParticipantRole.CO_HOST
                && p.getRole() != LiveSessionParticipant.ParticipantRole.MODERATOR) {
            throw new ForbiddenException("Only host/moderator can perform this action");
        }
    }

    private void upsertParticipantRole(LiveSession session, User user, LiveSessionParticipant.ParticipantRole role) {
        participantRepo.findBySessionIdAndUserId(session.getId(), user.getId())
                .ifPresentOrElse(existing -> {
                    existing.setRole(role);
                    participantRepo.save(existing);
                }, () -> participantRepo.save(LiveSessionParticipant.builder()
                        .session(session)
                        .user(user)
                        .role(role)
                        .joinedAt(Instant.now())
                        .build()));
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RoundSpec {
        private DebateRound.RoundType roundType;
        private Integer sequence;
        private Integer durationSeconds;
        private List<TurnSpec> turns;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class TurnSpec {
        private UUID userId;
        private DebateTeam.TeamCode teamCode;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class TeamSpec {
        private DebateTeam.TeamCode teamCode;
        private String name;
    }
}
