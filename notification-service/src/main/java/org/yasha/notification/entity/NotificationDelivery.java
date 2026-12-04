package org.yasha.notification.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification_deliveries")
@Getter @Setter @NoArgsConstructor
public class NotificationDelivery {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "notification_id", nullable = false) private UUID notificationId;
    @Column(nullable = false, length = 20) private String channel;
    @Column(nullable = false, length = 20) private String status;
    @Column(nullable = false) private Integer attempts = 0;
    @Column(name = "last_error", columnDefinition = "TEXT") private String lastError;
    @Column(name = "sent_at") private OffsetDateTime sentAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public static NotificationDelivery pending(UUID notificationId, String channel) {
        NotificationDelivery d = new NotificationDelivery();
        d.setNotificationId(notificationId);
        d.setChannel(channel);
        d.setStatus("PENDING");
        return d;
    }
}