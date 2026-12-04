package org.yasha.petservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.yasha.petservice.repository.PetAdRepository;
import org.yasha.petservice.service.ImageStorageService;
import org.yasha.petservice.dto.PhotoView;
import org.yasha.petservice.dto.PresignUploadRequest;
import org.yasha.petservice.dto.PresignedUploadResponse;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pets/{petAdId}/photos")
@RequiredArgsConstructor
public class PhotoController {

    private final ImageStorageService imageStorage;
    private final PetAdRepository petAdRepository;

    @PostMapping("/presign")
    public PresignedUploadResponse presign(@PathVariable UUID petAdId,
                                           @RequestBody @Valid PresignUploadRequest req,
                                           Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        petAdRepository.findByIdAndAuthorId(petAdId, userId)
                .orElseThrow(() -> new AccessDeniedException("not owner"));
        return imageStorage.presignUpload(petAdId, req.contentType(), req.fileSize());
    }

    @PostMapping("/{photoId}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable UUID petAdId, @PathVariable UUID photoId) {
        imageStorage.confirmUpload(petAdId, photoId);
    }

    @GetMapping
    public List<PhotoView> list(@PathVariable UUID petAdId) {
        return imageStorage.getPhotos(petAdId);
    }

    @DeleteMapping("/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID petAdId, @PathVariable UUID photoId, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        petAdRepository.findByIdAndAuthorId(petAdId, userId)
                .orElseThrow(() -> new AccessDeniedException("not owner"));
        imageStorage.delete(petAdId, photoId);
    }
}