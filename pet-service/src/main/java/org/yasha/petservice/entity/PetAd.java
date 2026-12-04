package org.yasha.petservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.locationtech.jts.geom.Point;
import org.yasha.petservice.enums.AdStatus;
import org.yasha.petservice.enums.AdType;
import org.yasha.petservice.enums.Species;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "pet_ads")
@Getter @Setter @NoArgsConstructor
public class PetAd {

    @Id
    private UUID id;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ad_type", nullable = false, length = 20)
    private AdType adType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AdStatus status = AdStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Species species;

    @Column(length = 100) private String breed;
    @Column(nullable = false, length = 100) private String color;
    @Column(name = "pet_name", length = 100) private String petName;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "special_marks", columnDefinition = "TEXT") private String specialMarks;

    @Column(name = "event_date", nullable = false) private LocalDate eventDate;

    @Column(nullable = false, columnDefinition = "geometry(Point,4326)")
    private Point location;

    @Column(name = "address_text", length = 500) private String addressText;
    @Column(name = "contact_phone", length = 20) private String contactPhone;
    @Column(name = "contact_email", length = 255) private String contactEmail;
    @Column(name = "contact_telegram", length = 100) private String contactTelegram;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
    @Column(name = "resolved_at") private OffsetDateTime resolvedAt;
    @Column(name = "expires_at") private OffsetDateTime expiresAt;

    @Version @Column(nullable = false) private Long version;

    @PreUpdate void preUpdate() { this.updatedAt = OffsetDateTime.now(); }
}