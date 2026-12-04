package org.yasha.petservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.yasha.petservice.dto.UpdatePetAdRequest;
import org.yasha.petservice.entity.PetAd;
import org.yasha.petservice.service.ImageStorageService;
import org.yasha.petservice.service.PetAdService;
import org.yasha.petservice.dto.CreatePetAdRequest;
import org.yasha.petservice.dto.PetAdResponse;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pets")
@RequiredArgsConstructor
public class PetAdController {

    private final PetAdService petAdService;
    private final ImageStorageService imageStorage;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PetAdResponse create(@RequestBody @Valid CreatePetAdRequest req, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        PetAd ad = petAdService.create(req, userId);
        return PetAdResponse.from(ad, imageStorage.getPhotos(ad.getId()));
    }

    @GetMapping("/{id}")
    public PetAdResponse get(@PathVariable UUID id) {
        PetAd ad = petAdService.get(id);
        return PetAdResponse.from(ad, imageStorage.getPhotos(ad.getId()));
    }

    @GetMapping
    public List<PetAdResponse> mine(Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        return petAdService.findMine(userId).stream()
                .map(ad -> PetAdResponse.from(ad, imageStorage.getPhotos(ad.getId())))
                .toList();
    }

    @PutMapping("/{id}")
    public PetAdResponse update(@PathVariable UUID id,
                                @RequestBody @Valid UpdatePetAdRequest req,
                                Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        PetAd ad = petAdService.update(id, userId, req);
        return PetAdResponse.from(ad, imageStorage.getPhotos(ad.getId()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        petAdService.delete(id, userId);
    }

    @PostMapping("/{id}/resolve")
    public PetAdResponse resolve(@PathVariable UUID id, Authentication auth) {
        UUID userId = UUID.fromString(auth.getName());
        PetAd ad = petAdService.resolve(id, userId);
        return PetAdResponse.from(ad, imageStorage.getPhotos(ad.getId()));
    }

    @GetMapping("/public/nearby")
    public List<PetAdResponse> nearby(@RequestParam double lat,
                                      @RequestParam double lng,
                                      @RequestParam(defaultValue = "5000") int radius,
                                      @RequestParam(defaultValue = "50") int limit) {
        return petAdService.findNearby(lat, lng, radius, limit).stream()
                .map(ad -> PetAdResponse.from(ad, imageStorage.getPhotos(ad.getId())))
                .toList();
    }
}