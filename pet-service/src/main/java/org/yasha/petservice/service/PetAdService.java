package org.yasha.petservice.service;

import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.common.event.PetAdCreatedEvent;
import org.yasha.common.event.PetAdDeletedEvent;
import org.yasha.common.event.PetAdResolvedEvent;
import org.yasha.common.event.PetAdUpdatedEvent;
import org.yasha.petservice.config.MinioProperties;
import org.yasha.petservice.entity.PetAd;
import org.yasha.petservice.entity.PetPhoto;
import org.yasha.petservice.enums.AdStatus;
import org.yasha.petservice.repository.MatchPairRepository;
import org.yasha.petservice.repository.PetAdRepository;
import org.yasha.petservice.repository.PetPhotoRepository;
import org.yasha.petservice.dto.CreatePetAdRequest;
import org.yasha.petservice.dto.UpdatePetAdRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PetAdService {

    private static final GeometryFactory GF = new GeometryFactory(new PrecisionModel(), 4326);
    private static final double COORD_EPSILON = 0.0001;   // ~11 метров

    private final PetAdRepository repository;
    private final PetPhotoRepository photoRepository;
    private final MatchPairRepository matchPairRepository;
    private final OutboxService outboxService;
    private final MinioClient minioClient;
    private final MinioProperties minioProps;

    @Transactional
    public PetAd create(CreatePetAdRequest req, UUID authorId) {
        var existing = repository.findById(req.id());
        if (existing.isPresent()) {
            if (!existing.get().getAuthorId().equals(authorId)) {
                throw new AccessDeniedException("id already taken by another user");
            }
            return existing.get();
        }
        PetAd ad = new PetAd();
        ad.setId(req.id());
        ad.setAuthorId(authorId);
        applyFields(ad, req.adType().name(), req.species().name(), req.breed(), req.color(),
                req.petName(), req.description(), req.specialMarks(), req.eventDate(),
                req.latitude(), req.longitude(), req.addressText(),
                req.contactPhone(), req.contactEmail(), req.contactTelegram());
        ad.setExpiresAt(OffsetDateTime.now().plusDays(60));
        repository.save(ad);

        outboxService.save("PetAd", ad.getId(), "pet.ad.created", new PetAdCreatedEvent(
                UUID.randomUUID(), ad.getId(), ad.getAuthorId(), ad.getAdType().name(),
                ad.getSpecies().name(), ad.getBreed(), ad.getColor(), ad.getPetName(),
                ad.getAddressText(), ad.getCreatedAt()));
        return ad;
    }

    @Transactional
    public PetAd update(UUID id, UUID authorId, UpdatePetAdRequest req) {
        PetAd ad = repository.findByIdAndAuthorId(id, authorId)
                .orElseThrow(() -> new AccessDeniedException("not owner"));

        if (ad.getStatus() == AdStatus.RESOLVED) {
            throw new IllegalStateException("cannot update resolved ad");
        }
        if (ad.getStatus() == AdStatus.ARCHIVED || ad.getStatus() == AdStatus.EXPIRED) {
            throw new IllegalStateException("cannot update archived or expired ad");
        }

        boolean significant = isSignificantChange(ad, req);

        applyFields(ad, req.adType().name(), req.species().name(), req.breed(), req.color(),
                req.petName(), req.description(), req.specialMarks(), req.eventDate(),
                req.latitude(), req.longitude(), req.addressText(),
                req.contactPhone(), req.contactEmail(), req.contactTelegram());
        ad.setUpdatedAt(OffsetDateTime.now());
        repository.save(ad);

        if (significant) {
            int deleted = matchPairRepository.deleteAllByAdId(id);
            log.info("Ad {} updated significantly, invalidated {} match pairs", id, deleted);
            // A попадёт в следующий run MatchingScheduler, потому что её нет в match_pairs
            outboxService.save("PetAd", ad.getId(), "pet.ad.updated",
                    new PetAdUpdatedEvent(UUID.randomUUID(), ad.getId(), ad.getAuthorId(),
                            true, ad.getUpdatedAt()));
        }
        return ad;
    }

    /**
     * Значимое изменение = то, что влияет на matching.
     * Косметика (описание, контакты) НЕ триггерит пересчёт.
     */
    private boolean isSignificantChange(PetAd ad, UpdatePetAdRequest req) {
        if (!Objects.equals(ad.getAdType().name(), req.adType().name())) return true;
        if (!Objects.equals(ad.getSpecies().name(), req.species().name())) return true;
        if (!Objects.equals(ad.getBreed(), req.breed())) return true;
        if (!Objects.equals(ad.getColor(), req.color())) return true;
        if (!Objects.equals(ad.getEventDate(), req.eventDate())) return true;

        // Сравниваем координаты с допуском (иначе округление даст ложные срабатывания)
        if (ad.getLocation() == null) return true;
        double dLat = Math.abs(ad.getLocation().getY() - req.latitude());
        double dLng = Math.abs(ad.getLocation().getX() - req.longitude());
        return dLat > COORD_EPSILON || dLng > COORD_EPSILON;
    }

    // ============ DELETE ============

    @Transactional
    public void delete(UUID id, UUID authorId) {
        PetAd ad = repository.findByIdAndAuthorId(id, authorId)
                .orElseThrow(() -> new AccessDeniedException("not owner"));

        // 1. Удаляем файлы из MinIO (best effort — не блокируем удаление при ошибке)
        List<PetPhoto> photos = photoRepository.findByPetAdId(id);
        for (PetPhoto photo : photos) {
            try {
                minioClient.removeObject(RemoveObjectArgs.builder()
                        .bucket(minioProps.getBucket())
                        .object(photo.getObjectKey())
                        .build());
            } catch (Exception e) {
                log.warn("MinIO delete failed for {}: {}", photo.getObjectKey(), e.getMessage());
            }
        }

        // 2. Удаляем из БД — CASCADE снесёт pet_photos и match_pairs
        repository.delete(ad);
        log.info("Ad {} deleted by author {}, {} photos removed from MinIO",
                id, authorId, photos.size());

        // 3. Публикуем событие (для будущих консьюмеров)
        outboxService.save("PetAd", id, "pet.ad.deleted",
                new PetAdDeletedEvent(UUID.randomUUID(), id, authorId, OffsetDateTime.now()));
    }

    // ============ READ ============

    @Transactional
    public PetAd resolve(UUID id, UUID authorId) {
        PetAd ad = repository.findByIdAndAuthorId(id, authorId)
                .orElseThrow(() -> new AccessDeniedException("not owner"));
        if (ad.getStatus() == AdStatus.RESOLVED) return ad;
        if (ad.getStatus() != AdStatus.ACTIVE) {
            throw new IllegalStateException("only ACTIVE ads can be resolved");
        }
        ad.setStatus(AdStatus.RESOLVED);
        ad.setResolvedAt(OffsetDateTime.now());
        repository.save(ad);
        outboxService.save("PetAd", ad.getId(), "pet.ad.resolved",
                new PetAdResolvedEvent(UUID.randomUUID(), ad.getId(), ad.getAuthorId(), ad.getResolvedAt()));
        return ad;
    }

    @Transactional(readOnly = true)
    public List<PetAd> findNearby(double lat, double lng, int radius, int limit) {
        return repository.findNearby(lat, lng, radius, limit);
    }

    @Transactional(readOnly = true)
    public List<PetAd> findMine(UUID authorId) {
        return repository.findByAuthorIdOrderByCreatedAtDesc(authorId);
    }

    @Transactional(readOnly = true)
    public PetAd get(UUID id) {
        return repository.findById(id).orElseThrow();
    }

    // ============ helpers ============

    private void applyFields(PetAd ad, String adType, String species, String breed, String color,
                             String petName, String description, String specialMarks,
                             java.time.LocalDate eventDate, double lat, double lng,
                             String addressText, String contactPhone, String contactEmail,
                             String contactTelegram) {
        ad.setAdType(org.yasha.petservice.enums.AdType.valueOf(adType));
        ad.setSpecies(org.yasha.petservice.enums.Species.valueOf(species));
        ad.setBreed(breed);
        ad.setColor(color);
        ad.setPetName(petName);
        ad.setDescription(description);
        ad.setSpecialMarks(specialMarks);
        ad.setEventDate(eventDate);
        ad.setLocation(point(lat, lng));
        ad.setAddressText(addressText);
        ad.setContactPhone(contactPhone);
        ad.setContactEmail(contactEmail);
        ad.setContactTelegram(contactTelegram);
    }

    private Point point(double lat, double lng) {
        Point p = GF.createPoint(new Coordinate(lng, lat)); // ВАЖНО: lng, lat
        p.setSRID(4326);
        return p;
    }
}