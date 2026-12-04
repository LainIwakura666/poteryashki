package org.yasha.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PetAdDeletedEvent(
        UUID eventId,
        UUID adId,
        UUID authorId,
        OffsetDateTime deletedAt
) {}