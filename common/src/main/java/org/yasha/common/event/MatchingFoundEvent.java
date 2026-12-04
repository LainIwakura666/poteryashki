package org.yasha.common.event;

import java.util.List;
import java.util.UUID;

public record MatchingFoundEvent(
        UUID eventId,
        UUID recipientUserId,
        List<MatchedAdPreview> matches
) {}