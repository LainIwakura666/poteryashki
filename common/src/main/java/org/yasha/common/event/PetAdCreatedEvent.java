package org.yasha.common.event;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PetAdCreatedEvent(
        UUID eventId,
        UUID adId,
        UUID authorId,
        String adType,
        String species,
        String breed,
        String color,
        String petName,
        String addressText,
        OffsetDateTime createdAt
) {}