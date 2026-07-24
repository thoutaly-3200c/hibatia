package com.collegeconnect.notification.service;

import com.collegeconnect.notification.entity.Notification;
import com.collegeconnect.notification.repository.NotificationRepository;
import com.collegeconnect.user.exception.ForbiddenException;
import lombok.RequiredArgsConstructor; import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.time.Instant; import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class NotificationService {

    private final NotificationRepository notifRepo;
    private final MongoTemplate mongoTemplate;

    @Async
    public void send(UUID recipientId, UUID actorId, String actorUsername, String actorAvatar,
                     Notification.NotificationType type, String message, String link,
                     String entityType, UUID entityId) {
        if (recipientId.equals(actorId)) return; // never notify yourself
        notifRepo.save(Notification.builder()
            .recipientId(recipientId).actorId(actorId).actorUsername(actorUsername)
            .actorAvatar(actorAvatar).notificationType(type).message(message)
            .link(link).entityType(entityType).entityId(entityId)
            .createdAt(Instant.now()).build());
    }

    public Page<Notification> getForUser(UUID userId, int page, int size) {
        return notifRepo.findByRecipientIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
    }

    public long getUnreadCount(UUID userId) {
        return notifRepo.countByRecipientIdAndIsReadFalse(userId);
    }

    public void markRead(String notifId, UUID userId) {
        notifRepo.findById(notifId).ifPresent(n -> {
            if (!n.getRecipientId().equals(userId)) throw new ForbiddenException("Not your notification");
            n.setIsRead(true);
            notifRepo.save(n);
        });
    }

    public void markAllRead(UUID userId) {
        Query q = Query.query(Criteria.where("recipient_id").is(userId).and("is_read").is(false));
        Update u = Update.update("is_read", true);
        mongoTemplate.updateMulti(q, u, Notification.class);
    }

    public void deleteAll(UUID userId) {
        notifRepo.deleteByRecipientId(userId);
    }
}
