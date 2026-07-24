package com.collegeconnect.feed.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.UUID;

/**
 * Feed item — stored in MongoDB.
 * A feed item is a denormalized snapshot of content
 * distributed to followers' timelines.
 */
@Document(collection = "feed_items")
@CompoundIndex(name = "idx_feed_user_time", def = "{'recipient_id': 1, 'created_at': -1}")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FeedItem {

    @Id
    private String id;

    /** The user whose feed this item appears in */
    @Indexed
    @Field("recipient_id")
    private UUID recipientId;

    /** The user who created the content */
    @Field("actor_id")
    private UUID actorId;

    @Field("actor_username")
    private String actorUsername;

    @Field("actor_avatar")
    private String actorAvatar;

    @Field("content_type")
    private ContentType contentType;

    /** ID of the original content (post, article, question, etc.) */
    @Field("content_id")
    private UUID contentId;

    /** Short preview text (first ~200 chars of content) */
    @Field("preview")
    private String preview;

    @Field("community_id")
    private UUID communityId;

    @Field("community_name")
    private String communityName;

    /** The feed action type */
    @Field("feed_type")
    private FeedType feedType;

    @Indexed
    @Field("created_at")
    private Instant createdAt;

    @Field("is_read")
    @Builder.Default
    private Boolean isRead = false;

    public enum ContentType {
        POST, ARTICLE, VIDEO, RESOURCE, QUESTION, ANSWER, EVENT, ANNOUNCEMENT, PROJECT
    }

    public enum FeedType {
        FOLLOWING_POSTED,     // Someone you follow posted
        COMMUNITY_POST,       // New post in a community you're in
        TOPIC_UPDATE,         // New content in a topic you follow
        PROJECT_UPDATE,       // Project milestone/update you're contributing to
        NEW_FOLLOWER,         // Someone followed you
        ANSWER_ACCEPTED,      // Your answer was accepted
        QUESTION_ANSWERED     // Your question got an answer
    }
}
