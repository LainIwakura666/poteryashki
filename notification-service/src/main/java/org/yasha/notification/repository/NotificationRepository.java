package org.yasha.notification.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.yasha.notification.entity.Notification;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByRecipientIdOrderByCreatedAtDesc(UUID recipientId, Pageable pageable);
    long countByRecipientIdAndReadAtIsNull(UUID recipientId);

    @Modifying
    @Query("""
    UPDATE Notification n
    SET n.readAt = :now
    WHERE n.recipientId = :userId AND n.readAt IS NULL
""")
    int markAllReadForUser(@Param("userId") UUID userId, @Param("now") OffsetDateTime now);
}