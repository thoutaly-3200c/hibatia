package com.collegeconnect.feed.repository;

import com.collegeconnect.feed.entity.FeedItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface FeedRepository extends MongoRepository<FeedItem, String> {
    Page<FeedItem> findByRecipientIdOrderByCreatedAtDesc(UUID recipientId, Pageable pageable);
    Page<FeedItem> findByRecipientIdAndCommunityIdOrderByCreatedAtDesc(UUID recipientId, UUID communityId, Pageable pageable);
    long countByRecipientIdAndIsReadFalse(UUID recipientId);
}
