package org.yasha.petservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.yasha.petservice.entity.PetAd;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PetAdRepository extends JpaRepository<PetAd, UUID> {

    Optional<PetAd> findByIdAndAuthorId(UUID id, UUID authorId);

    List<PetAd> findByAuthorIdOrderByCreatedAtDesc(UUID authorId);

    @Query(value = """
        SELECT * FROM pet_ads
        WHERE status = 'ACTIVE'
          AND ST_DWithin(
                location::geography,
                ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
                :radiusMeters)
        ORDER BY event_date DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<PetAd> findNearby(@Param("lat") double lat,
                           @Param("lng") double lng,
                           @Param("radiusMeters") int radiusMeters,
                           @Param("limit") int limit);

    @Query(value = """
        SELECT * FROM pet_ads c
        WHERE c.status = 'ACTIVE'
          AND c.ad_type <> :sourceType
          AND c.species = :species
          AND c.id <> :sourceId
          AND c.author_id <> :authorId
          AND ST_DWithin(
                c.location::geography,
                (SELECT location FROM pet_ads WHERE id = :sourceId)::geography,
                :radiusMeters)
          AND c.event_date BETWEEN
                (SELECT event_date FROM pet_ads WHERE id = :sourceId) - INTERVAL '7 days'
                AND (SELECT event_date FROM pet_ads WHERE id = :sourceId) + INTERVAL '7 days'
        ORDER BY c.event_date DESC
        LIMIT 50
        """, nativeQuery = true)
    List<PetAd> findSimilarCandidates(@Param("sourceId") UUID sourceId,
                                      @Param("authorId") UUID authorId,
                                      @Param("sourceType") String sourceType,
                                      @Param("species") String species,
                                      @Param("radiusMeters") int radiusMeters);

    @Query(value = """
    SELECT DISTINCT pa.* FROM pet_ads pa
    WHERE pa.status = 'ACTIVE'
      AND GREATEST(pa.created_at, pa.updated_at) > now() - (:days || ' days')::interval
      AND pa.id NOT IN (SELECT source_ad_id FROM match_pairs)
    """, nativeQuery = true)
    List<PetAd> findAdsWithoutMatching(@Param("days") int days);
}