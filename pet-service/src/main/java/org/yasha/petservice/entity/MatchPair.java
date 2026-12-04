package org.yasha.petservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "match_pairs")
@Getter @Setter @NoArgsConstructor
public class MatchPair {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "source_ad_id", nullable = false) private UUID sourceAdId;
    @Column(name = "matched_ad_id", nullable = false) private UUID matchedAdId;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal score;
    @Column(name = "notified_at") private OffsetDateTime notifiedAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public MatchPair(UUID sourceAdId, UUID matchedAdId, BigDecimal score) {
        this.sourceAdId = sourceAdId;
        this.matchedAdId = matchedAdId;
        this.score = score;
    }
}