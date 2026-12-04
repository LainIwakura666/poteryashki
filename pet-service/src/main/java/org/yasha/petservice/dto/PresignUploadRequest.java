package org.yasha.petservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record PresignUploadRequest(
        @NotBlank String contentType,
        @Positive long fileSize
) {}