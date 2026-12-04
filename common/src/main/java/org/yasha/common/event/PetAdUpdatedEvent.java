package org.yasha.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PetAdUpdatedEvent(
        UUID eventId,
        UUID adId,
        UUID authorId,
        boolean significantChange,
        OffsetDateTime updatedAt
) {}