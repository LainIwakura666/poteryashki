package org.yasha.petservice.dto;

import jakarta.validation.constraints.*;
import org.yasha.petservice.enums.AdType;
import org.yasha.petservice.enums.Species;

import java.time.LocalDate;
import java.util.UUID;

public record CreatePetAdRequest(
        @NotNull UUID id,
        @NotNull AdType adType,
        @NotNull Species species,
        String breed,
        @NotBlank String color,
        String petName,
        String description,
        String specialMarks,
        @NotNull LocalDate eventDate,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        String addressText,
        String contactPhone,
        @Email String contactEmail,
        String contactTelegram
) {}