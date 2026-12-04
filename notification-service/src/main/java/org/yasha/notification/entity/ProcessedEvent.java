package org.yasha.notification.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "processed_events")
@Getter @Setter @NoArgsConstructor
public class ProcessedEvent {

    @Id
    private UUID eventId;

    private OffsetDateTime processedAt = OffsetDateTime.now();

    public ProcessedEvent(UUID eventId) { this.eventId = eventId; }
}
