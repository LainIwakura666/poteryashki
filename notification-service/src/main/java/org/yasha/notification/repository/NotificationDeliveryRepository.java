package org.yasha.notification.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.yasha.notification.entity.NotificationDelivery;

import java.util.List;
import java.util.UUID;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {
    @Query("""
    SELECT d FROM NotificationDelivery d
    WHERE d.status IN ('PENDING', 'FAILED') AND d.attempts < :maxAttempts
""")
    List<NotificationDelivery> findRetryable(@Param("maxAttempts") int maxAttempts);
}
