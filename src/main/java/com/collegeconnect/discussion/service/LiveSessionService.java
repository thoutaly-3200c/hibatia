package com.collegeconnect.discussion.service;

import com.collegeconnect.discussion.dto.WsPayloads;
import com.collegeconnect.discussion.entity.*;
import com.collegeconnect.discussion.repository.*;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class LiveSessionService {

    private final LiveSessionRepository            sessionRepo;
    private final LiveSessionParticipantRepository participantRepo;
    private final ChatroomService                  chatroomService;
    private final RedisPubSubService               pubSub;
    private final UserRepository                   userRepo;
    private final AgoraTokenService                agoraTokenService;
    private final DebateSessionRepository          debateSessionRepo;
    private final DebateDebaterRepository          debateDebaterRepo;
    private final DebateJudgeRepository            debateJudgeRepo;
    private final DebateInviteRepository           debateInviteRepo;
    private final DebateService                    debateService;

    // ── Schedule session ──────────────────────────────────────────────────────
    @Transactional
    public LiveSession schedule(UUID hostId, String title, String description,
                                String thumbnailUrl, UUID communityId,
                                Chatroom.ChatContext contextType, UUID contextId,
                                LiveSession.SessionType sessionType, Instant scheduledAt,
                                Integer maxViewers, boolean isPublic, boolean handRaiseEnabled) {
        User host = findUser(hostId);

        LiveSession session = LiveSession.builder()
                .host(host)
                .title(title)
                .description(description)
                .thumbnailUrl(thumbnailUrl)
                .communityId(communityId)
                .contextType(contextType != null ? contextType : Chatroom.ChatContext.GENERAL)
                .contextId(contextId)
                .sessionType(sessionType)
                .scheduledAt(scheduledAt)
                .maxViewers(maxViewers)
                .isPublic(isPublic)
                .handRaiseEnabled(handRaiseEnabled)
                .build();

        LiveSession saved = sessionRepo.save(session);

        if (saved.getSessionType() == LiveSession.SessionType.DEBATE) {
            debateSessionRepo.save(DebateSession.builder()
                    .session(saved)
                    .build());
        }

        return saved;
    }


    // ── Start session (go LIVE) ───────────────────────────────────────────────
    @Transactional
    public LiveSession start(UUID sessionId, UUID hostId) {
        LiveSession session = findSession(sessionId);
        requireHost(session, hostId);

        if (session.getStatus() != LiveSession.SessionStatus.SCHEDULED)
            throw new BadRequestException("Only scheduled sessions can be started");

        // Auto-create a linked chatroom for live Q&A
        Chatroom chatroom = chatroomService.create(
                hostId,
                "💬 " + session.getTitle(),
                "Live session chat — " + session.getTitle(),
                session.getCommunityId(),
                session.getContextType(),
                session.getContextId(),
                Chatroom.RoomType.GROUP
        );

        // Generate stream channel identifier
        String channel = "session-" + sessionId.toString().replace("-", "").substring(0, 16);
        String joinUrl  = buildJoinUrl(sessionId, channel);

        session.setStatus(LiveSession.SessionStatus.LIVE);
        session.setStartedAt(Instant.now());
        session.setStreamChannel(channel);
        session.setJoinUrl(joinUrl);
        session.setChatroomId(chatroom.getId());
        sessionRepo.save(session);

        // Add host as participant
        participantRepo.save(LiveSessionParticipant.builder()
                .session(session)
                .user(session.getHost())
                .role(LiveSessionParticipant.ParticipantRole.HOST)
                .joinedAt(Instant.now())
                .build());

        // Broadcast status change to all subscribers
        pubSub.publishLiveEvent(sessionId, WsPayloads.SessionStatusEvent.builder()
                .sessionId(sessionId)
                .status("LIVE")
                .timestamp(Instant.now())
                .build());

        if (session.getSessionType() == LiveSession.SessionType.DEBATE) {
            debateService.onSessionStarted(sessionId, hostId);
        }

        log.info("Live session started: {} [{}], channel={}", title(session), sessionId, channel);
        return session;
    }

    // ── End session ───────────────────────────────────────────────────────────
    @Transactional
    public LiveSession end(UUID sessionId, UUID hostId, String recordingUrl) {
        LiveSession session = findSession(sessionId);
        requireHost(session, hostId);

        if (session.getStatus() != LiveSession.SessionStatus.LIVE)
            throw new BadRequestException("Only live sessions can be ended");

        // Mark all still-active participants as left
        participantRepo.findBySessionIdAndLeftAtIsNull(sessionId, Pageable.unpaged())
                .forEach(p -> {
                    p.setLeftAt(Instant.now());
                    participantRepo.save(p);
                });

        session.setStatus(LiveSession.SessionStatus.ENDED);
        session.setEndedAt(Instant.now());
        session.setCurrentViewers(0);
        if (recordingUrl != null) session.setRecordingUrl(recordingUrl);
        sessionRepo.save(session);

        pubSub.publishLiveEvent(sessionId, WsPayloads.SessionStatusEvent.builder()
                .sessionId(sessionId)
                .status("ENDED")
                .timestamp(Instant.now())
                .build());

        if (session.getSessionType() == LiveSession.SessionType.DEBATE) {
            debateService.onSessionEnded(sessionId, hostId);
        }

        log.info("Live session ended: {}", sessionId);
        return session;
    }

    // ── Join session ──────────────────────────────────────────────────────────
    @Transactional
    public LiveSessionParticipant join(UUID sessionId, UUID userId) {
        LiveSession session = findSession(sessionId);

        if (session.getStatus() != LiveSession.SessionStatus.LIVE)
            throw new BadRequestException("Session is not live");
        if (session.getMaxViewers() != null
                && session.getCurrentViewers() >= session.getMaxViewers())
            throw new BadRequestException("Session is full");

        User user = findUser(userId);

        // Upsert — rejoin if left previously
        LiveSessionParticipant.ParticipantRole role = resolveParticipantRole(session, userId);

        LiveSessionParticipant participant = participantRepo
                .findBySessionIdAndUserId(sessionId, userId)
                .map(p -> {
                    p.setLeftAt(null);
                    p.setJoinedAt(Instant.now());
                    p.setRole(role);
                    return p;
                })
                .orElseGet(() -> LiveSessionParticipant.builder()
                        .session(session).user(user)
                        .role(role)
                        .joinedAt(Instant.now()).build());

        participantRepo.save(participant);

        // Update viewer counts
        sessionRepo.updateCurrentViewers(sessionId, 1);
        sessionRepo.incrementTotalViewers(sessionId);
        int newCount = session.getCurrentViewers() + 1;
        if (newCount > session.getPeakViewers())
            sessionRepo.updatePeakViewers(sessionId, newCount);

        // Broadcast viewer count update
        pubSub.publishLiveEvent(sessionId, WsPayloads.ViewerCountEvent.builder()
                .sessionId(sessionId)
                .currentViewers(newCount)
                .peakViewers(Math.max(newCount, session.getPeakViewers()))
                .build());

        return participant;
    }

    // ── Leave session ─────────────────────────────────────────────────────────
    @Transactional
    public void leave(UUID sessionId, UUID userId) {
        participantRepo.findBySessionIdAndUserId(sessionId, userId).ifPresent(p -> {
            p.setLeftAt(Instant.now());
            p.setHandRaised(false);
            participantRepo.save(p);
        });

        sessionRepo.updateCurrentViewers(sessionId, -1);
        int newCount = Math.max(0, findSession(sessionId).getCurrentViewers() - 1);
        pubSub.publishLiveEvent(sessionId, WsPayloads.ViewerCountEvent.builder()
                .sessionId(sessionId).currentViewers(newCount).build());
    }

    // ── Hand raise ────────────────────────────────────────────────────────────
    @Transactional
    public void setHandRaised(UUID sessionId, UUID userId, boolean raised) {
        LiveSession session = findSession(sessionId);
        if (!session.getHandRaiseEnabled())
            throw new BadRequestException("Hand-raise is not enabled for this session");
        if (session.getSessionType() == LiveSession.SessionType.DEBATE) {
            debateSessionRepo.findById(sessionId).ifPresent(debate -> {
                if (!debate.getQuestionsEnabled())
                    throw new BadRequestException("Questions are not enabled for this debate");
            });
        }

        LiveSessionParticipant p = participantRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Not a participant"));
        p.setHandRaised(raised);
        participantRepo.save(p);

        User user = findUser(userId);
        pubSub.publishHandRaise(sessionId, WsPayloads.HandRaiseEvent.builder()
                .sessionId(sessionId)
                .userId(userId)
                .username(user.getUsername())
                .raised(raised)
                .build());
    }

    // ── Promote viewer to speaker ─────────────────────────────────────────────
    @Transactional
    public void promoteToSpeaker(UUID sessionId, UUID hostId, UUID targetId) {
        requireHostOrCoHost(sessionId, hostId);
        LiveSessionParticipant p = participantRepo.findBySessionIdAndUserId(sessionId, targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Participant not found"));
        p.setRole(LiveSessionParticipant.ParticipantRole.SPEAKER);
        p.setHandRaised(false);
        participantRepo.save(p);
    }

    // ── Mute participant ──────────────────────────────────────────────────────
    @Transactional
    public void muteParticipant(UUID sessionId, UUID hostId, UUID targetId) {
        requireHostOrCoHost(sessionId, hostId);
        participantRepo.findBySessionIdAndUserId(sessionId, targetId).ifPresent(p -> {
            p.setIsMuted(true);
            participantRepo.save(p);
        });
    }

    // ── Generate stream token ─────────────────────────────────────────────────

    /**
     * Returns a short-lived token the client uses to connect to the
     * streaming provider (Agora / Livekit / Jitsi).
     *
     * In production this calls the provider SDK. Here we return a
     * placeholder that documents exactly what to replace.
     */
    public String generateStreamToken(UUID sessionId, UUID userId) {
        LiveSession session = findSession(sessionId);
        if (session.getStatus() != LiveSession.SessionStatus.LIVE)
            throw new BadRequestException("Session is not live");
        LiveSessionParticipant participant = participantRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ForbiddenException("Not a participant of this session"));

        io.agora.media.RtcTokenBuilder2.Role role =
                (participant.getRole() == LiveSessionParticipant.ParticipantRole.VIEWER
                        || participant.getRole() == LiveSessionParticipant.ParticipantRole.JUDGE)
                        ? io.agora.media.RtcTokenBuilder2.Role.ROLE_SUBSCRIBER
                        : io.agora.media.RtcTokenBuilder2.Role.ROLE_PUBLISHER;

        return agoraTokenService.buildToken(
                session.getStreamChannel(),
                userId.toString(),
                role
        );
    }

    // ── Queries ───────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public LiveSession getById(UUID id) { return findSession(id); }

    @Transactional(readOnly = true)
    public Page<LiveSession> getLiveSessions(int page, int size) {
        return sessionRepo.findByStatusOrderByScheduledAtAsc(
                LiveSession.SessionStatus.LIVE, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<LiveSession> getScheduled(UUID communityId, int page, int size) {
        return sessionRepo.findByCommunityIdAndStatusOrderByScheduledAtAsc(
                communityId, LiveSession.SessionStatus.SCHEDULED, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public List<LiveSessionParticipant> getRaisedHands(UUID sessionId, UUID requesterId) {
        requireHostOrCoHost(sessionId, requesterId);
        return participantRepo.findRaisedHands(sessionId);
    }

    @Transactional(readOnly = true)
    public Page<LiveSessionParticipant> getActiveParticipants(UUID sessionId, int page, int size) {
        return participantRepo.findBySessionIdAndLeftAtIsNull(
                sessionId, PageRequest.of(page, size));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private LiveSession findSession(UUID id) {
        return sessionRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Live session not found"));
    }

    private User findUser(UUID id) {
        return userRepo.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void requireHost(LiveSession session, UUID userId) {
        if (!session.getHost().getId().equals(userId))
            throw new ForbiddenException("Only the session host can perform this action");
    }

    private void requireHostOrCoHost(UUID sessionId, UUID userId) {
        LiveSessionParticipant p = participantRepo.findBySessionIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ForbiddenException("Not a participant"));
        if (p.getRole() != LiveSessionParticipant.ParticipantRole.HOST
                && p.getRole() != LiveSessionParticipant.ParticipantRole.CO_HOST
                && p.getRole() != LiveSessionParticipant.ParticipantRole.MODERATOR)
            throw new ForbiddenException("Only host or co-host can perform this action");
    }

    private String buildJoinUrl(UUID sessionId, String channel) {
        return "/live/" + sessionId + "?channel=" + channel;
    }

    private String title(LiveSession s) { return s.getTitle(); }

    private LiveSessionParticipant.ParticipantRole resolveParticipantRole(LiveSession session, UUID userId) {
        if (session.getHost().getId().equals(userId)) {
            return LiveSessionParticipant.ParticipantRole.HOST;
        }

        if (session.getSessionType() != LiveSession.SessionType.DEBATE) {
            return LiveSessionParticipant.ParticipantRole.VIEWER;
        }

        if (debateDebaterRepo.existsBySessionIdAndUserId(session.getId(), userId)) {
            return LiveSessionParticipant.ParticipantRole.DEBATER;
        }
        if (debateJudgeRepo.existsBySessionIdAndUserId(session.getId(), userId)) {
            return LiveSessionParticipant.ParticipantRole.JUDGE;
        }
        DebateInvite invite = debateInviteRepo.findBySessionIdAndUserId(session.getId(), userId).orElse(null);
        if (!session.getIsPublic() && invite == null) {
            throw new ForbiddenException("Private debate: invite required");
        }
        if (invite != null && invite.getRole() == DebateInvite.InviteRole.MODERATOR) {
            return LiveSessionParticipant.ParticipantRole.MODERATOR;
        }
        return LiveSessionParticipant.ParticipantRole.VIEWER;
    }
}
