package org.yasha.petservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yasha.petservice.entity.PetPhoto;
import org.yasha.petservice.enums.PhotoStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PetPhotoRepository extends JpaRepository<PetPhoto, UUID> {
    List<PetPhoto> findByPetAdIdAndStatusOrderBySortOrderAsc(UUID petAdId, PhotoStatus status);
    Optional<PetPhoto> findByIdAndPetAdId(UUID id, UUID petAdId);
    long countByPetAdId(UUID petAdId);
    List<PetPhoto> findByPetAdId(UUID petAdId);
}