package org.yasha.petservice.dto;

import java.util.UUID;

public record PhotoView(
        UUID id,
        String url
) {}