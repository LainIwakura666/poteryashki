package org.yasha.notification.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor
public class Notification {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "recipient_id", nullable = false) private UUID recipientId;
    @Column(nullable = false, length = 50) private String type;
    @Column(nullable = false, length = 255) private String title;
    @Column(nullable = false, columnDefinition = "TEXT") private String body;
    @Column(columnDefinition = "jsonb") private String payload;
    @Column(name = "read_at") private OffsetDateTime readAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Notification(UUID recipientId, String type, String title, String body, String payload) {
        this.recipientId = recipientId;
        this.type = type;
        this.title = title;
        this.body = body;
        this.payload = payload;
    }
}