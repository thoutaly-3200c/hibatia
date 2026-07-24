package com.collegeconnect.discussion.repository;

import com.collegeconnect.discussion.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {

    /**
     * Cursor-based pagination — load messages BEFORE a given timestamp.
     * More efficient than OFFSET for chat history.
     */
    List<ChatMessage> findByChatroomIdAndSentAtBeforeAndIsDeletedFalse(
            UUID chatroomId, Instant before, Pageable pageable);

    /** Initial load — latest N messages */
    List<ChatMessage> findByChatroomIdAndIsDeletedFalseOrderBySentAtDesc(
            UUID chatroomId, Pageable pageable);

    /** Count unread messages since a user's lastReadAt */
    long countByChatroomIdAndSentAtAfterAndSenderIdNot(
            UUID chatroomId, Instant after, UUID excludeUserId);

    /** Search within a chatroom */
    @Query("{ 'chatroom_id': ?0, 'content': { $regex: ?1, $options: 'i' }, 'is_deleted': false }")
    Page<ChatMessage> searchInRoom(UUID chatroomId, String query, Pageable pageable);

    /** All messages from a specific sender in a room */
    List<ChatMessage> findByChatroomIdAndSenderIdAndIsDeletedFalseOrderBySentAtDesc(
            UUID chatroomId, UUID senderId, Pageable pageable);
}
