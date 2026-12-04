package org.yasha.common.event;

import java.util.UUID;

public record MatchedAdPreview(
        UUID adId,
        String species,
        String breed,
        String color,
        String addressText,
        double score
) {}