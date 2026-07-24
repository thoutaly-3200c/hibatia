package com.collegeconnect.feed.service;

import com.collegeconnect.feed.entity.FeedItem;
import com.collegeconnect.feed.repository.FeedRepository;
import com.collegeconnect.user.repository.UserFollowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Slf4j
public class FeedService {

    private final FeedRepository    feedRepo;
    private final UserFollowRepository followRepo;

    // ── Get User Timeline ─────────────────────────────────────────────────────

    public Page<FeedItem> getGeneralTimeline(UUID userId, int page, int size) {
        return feedRepo.findByRecipientIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));
    }

    public Page<FeedItem> getCommunityTimeline(UUID userId, UUID communityId, int page, int size) {
        return feedRepo.findByRecipientIdAndCommunityIdOrderByCreatedAtDesc(
                userId, communityId, PageRequest.of(page, size));
    }

    public long getUnreadCount(UUID userId) {
        return feedRepo.countByRecipientIdAndIsReadFalse(userId);
    }

    // ── Fanout: Distribute content to followers ───────────────────────────────

    /**
     * Called asynchronously when a user creates content.
     * Creates a feed item for every follower of the actor.
     * For large follower counts this should use a message queue (Kafka/RabbitMQ).
     */
    @Async
    public void fanoutToFollowers(UUID actorId, String actorUsername, String actorAvatar,
                                   FeedItem.ContentType contentType, UUID contentId,
                                   String preview, UUID communityId, String communityName) {
        try {
            // Get all followers of the actor (paginated to avoid memory issues)
            int page = 0;
            int batchSize = 500;
            Page<com.collegeconnect.user.entity.UserFollow> followers;

            do {
                followers = followRepo.findByFollowingId(actorId, PageRequest.of(page, batchSize));
                List<FeedItem> items = followers.getContent().stream()
                        .map(f -> FeedItem.builder()
                                .recipientId(f.getFollower().getId())
                                .actorId(actorId)
                                .actorUsername(actorUsername)
                                .actorAvatar(actorAvatar)
                                .contentType(contentType)
                                .contentId(contentId)
                                .preview(preview)
                                .communityId(communityId)
                                .communityName(communityName)
                                .feedType(FeedItem.FeedType.FOLLOWING_POSTED)
                                .createdAt(Instant.now())
                                .build())
                        .collect(Collectors.toList());

                if (!items.isEmpty()) feedRepo.saveAll(items);
                page++;

            } while (!followers.isLast());

            log.debug("Fanout complete for actor {} — {} followers notified", actorId, followers.getTotalElements());
        } catch (Exception e) {
            log.error("Fanout failed for actor {}: {}", actorId, e.getMessage());
        }
    }

    /**
     * Push a single targeted feed item (e.g. answer accepted, new follower).
     */
    public void pushTargeted(UUID recipientId, UUID actorId, String actorUsername,
                              FeedItem.ContentType contentType, UUID contentId,
                              String preview, FeedItem.FeedType feedType) {
        feedRepo.save(FeedItem.builder()
                .recipientId(recipientId)
                .actorId(actorId)
                .actorUsername(actorUsername)
                .contentType(contentType)
                .contentId(contentId)
                .preview(preview)
                .feedType(feedType)
                .createdAt(Instant.now())
                .build());
    }

    // ── Mark as Read ──────────────────────────────────────────────────────────

    public void markRead(String feedItemId, UUID userId) {
        feedRepo.findById(feedItemId).ifPresent(item -> {
            if (item.getRecipientId().equals(userId)) {
                item.setIsRead(true);
                feedRepo.save(item);
            }
        });
    }
}
