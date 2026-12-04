package org.yasha.petservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.yasha.petservice.enums.PhotoStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "pet_photos")
@Getter @Setter @NoArgsConstructor
public class PetPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "pet_ad_id", nullable = false) private UUID petAdId;
    @Column(name = "object_key", nullable = false, unique = true, length = 500)
    private String objectKey;
    @Column(name = "content_type", nullable = false, length = 50) private String contentType;
    @Column(name = "file_size", nullable = false) private Long fileSize;
    @Column(name = "sort_order", nullable = false) private Integer sortOrder = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PhotoStatus status = PhotoStatus.VALIDATED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}