package org.yasha.petservice.dto;

import java.util.UUID;

public record PresignedUploadResponse(
        String uploadUrl,
        String objectKey,
        UUID photoId
) {}