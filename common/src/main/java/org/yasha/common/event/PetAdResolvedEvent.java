package org.yasha.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PetAdResolvedEvent(
        UUID eventId,
        UUID adId,
        UUID authorId,
        OffsetDateTime resolvedAt
) {}