package com.collegeconnect.user.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.UUID;

/**
 * Stored in MongoDB — high-volume append-only activity log.
 * Used for: feed generation, reputation recalculation, profile stats.
 */
@Document(collection = "user_activities")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserActivity {

    @Id
    private String id;

    @Indexed
    @Field("user_id")
    private UUID userId;

    @Indexed
    @Field("activity_type")
    private ActivityType activityType;

    /** ID of the related entity (post, answer, resource, etc.) */
    @Field("target_id")
    private String targetId;

    @Field("target_type")
    private String targetType;

    /** Reputation points delta for this action */
    @Field("reputation_delta")
    private int reputationDelta;

    @Indexed
    @Field("created_at")
    private Instant createdAt;

    public enum ActivityType {
        POST_CREATED,
        POST_LIKED,
        POST_SHARED,
        ANSWER_WRITTEN,
        ANSWER_ACCEPTED,
        ANSWER_UPVOTED,
        ANSWER_DOWNVOTED,
        RESOURCE_UPLOADED,
        RESOURCE_APPROVED,
        PROJECT_CONTRIBUTED,
        EVENT_ATTENDED,
        COMMUNITY_JOINED,
        TOPIC_FOLLOWED,
        POST_FLAGGED
    }
}
