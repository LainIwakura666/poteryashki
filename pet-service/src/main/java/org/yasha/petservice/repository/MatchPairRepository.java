package org.yasha.petservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.yasha.petservice.entity.MatchPair;

import java.util.List;
import java.util.UUID;

public interface MatchPairRepository extends JpaRepository<MatchPair, UUID> {

    @Query("SELECT m FROM MatchPair m WHERE m.notifiedAt IS NULL")
    List<MatchPair> findUnnotified();

    @Modifying
    @Query(value = """
        INSERT INTO match_pairs (id, source_ad_id, matched_ad_id, score, created_at)
        VALUES (gen_random_uuid(), :sourceId, :matchedId, :score, now())
        ON CONFLICT (source_ad_id, matched_ad_id) DO NOTHING
        """, nativeQuery = true)
    void insertIfAbsent(@Param("sourceId") UUID sourceId,
                        @Param("matchedId") UUID matchedId,
                        @Param("score") double score);

    /**
     * Удаляет ВСЕ пары, где участвует это объявление (в любом направлении).
     * Нужно при значимом обновлении, чтобы matching пересчитал совпадения.
     */
    @Modifying
    @Query("DELETE FROM MatchPair m WHERE m.sourceAdId = :adId OR m.matchedAdId = :adId")
    int deleteAllByAdId(@Param("adId") UUID adId);
}