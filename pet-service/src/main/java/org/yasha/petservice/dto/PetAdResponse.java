package org.yasha.petservice.dto;

import org.yasha.petservice.entity.PetAd;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PetAdResponse(
        UUID id, UUID authorId, String adType, String status, String species,
        String breed, String color, String petName, String description,
        String specialMarks, LocalDate eventDate, Double latitude, Double longitude,
        String addressText, String contactPhone, String contactEmail, String contactTelegram,
        List<PhotoView> photos, OffsetDateTime createdAt, OffsetDateTime resolvedAt
) {
    public static PetAdResponse from(PetAd ad, List<PhotoView> photos) {
        return new PetAdResponse(
                ad.getId(), ad.getAuthorId(), ad.getAdType().name(), ad.getStatus().name(),
                ad.getSpecies().name(), ad.getBreed(), ad.getColor(), ad.getPetName(),
                ad.getDescription(), ad.getSpecialMarks(), ad.getEventDate(),
                ad.getLocation() != null ? ad.getLocation().getY() : null,
                ad.getLocation() != null ? ad.getLocation().getX() : null,
                ad.getAddressText(), ad.getContactPhone(), ad.getContactEmail(),
                ad.getContactTelegram(), photos, ad.getCreatedAt(), ad.getResolvedAt()
        );
    }
}