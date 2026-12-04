package org.yasha.petservice.service;

import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasha.petservice.config.MinioProperties;
import org.yasha.petservice.entity.PetPhoto;
import org.yasha.petservice.enums.PhotoStatus;
import org.yasha.petservice.repository.PetPhotoRepository;
import org.yasha.petservice.dto.PhotoView;
import org.yasha.petservice.dto.PresignedUploadResponse;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageStorageService {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_SIZE = 10L * 1024 * 1024;

    private final MinioClient minioClient;
    private final MinioClient minioPresignClient;
    private final MinioProperties props;
    private final PetPhotoRepository photoRepository;

    @Transactional
    public PresignedUploadResponse presignUpload(UUID petAdId, String contentType, long fileSize) {
        if (!ALLOWED.contains(contentType)) throw new IllegalArgumentException("unsupported type");
        if (fileSize <= 0 || fileSize > MAX_SIZE) throw new IllegalArgumentException("invalid size");
        long count = photoRepository.countByPetAdId(petAdId);
        if (count >= 10) throw new IllegalStateException("max 10 photos per ad");

        String ext = switch (contentType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "bin";
        };
        String objectKey = "pets/" + petAdId + "/" + UUID.randomUUID() + "." + ext;

        PetPhoto photo = new PetPhoto();
        photo.setPetAdId(petAdId);
        photo.setObjectKey(objectKey);
        photo.setContentType(contentType);
        photo.setFileSize(fileSize);
        photo.setSortOrder((int) count);
        photo.setStatus(PhotoStatus.PENDING);
        photoRepository.save(photo);

        String url = presign(objectKey, "PUT", props.getPresignPutExpiryMinutes(), TimeUnit.MINUTES);
        return new PresignedUploadResponse(url, objectKey, photo.getId());
    }

    @Transactional
    public void confirmUpload(UUID petAdId, UUID photoId) {
        PetPhoto photo = photoRepository.findByIdAndPetAdId(photoId, petAdId)
                .orElseThrow(() -> new NoSuchElementException("photo not found"));

        try {
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder().bucket(props.getBucket()).object(photo.getObjectKey()).build());
            if (stat.size() > MAX_SIZE) {
                minioClient.removeObject(RemoveObjectArgs.builder()
                        .bucket(props.getBucket()).object(photo.getObjectKey()).build());
                photo.setStatus(PhotoStatus.REJECTED);
                photoRepository.save(photo);
                throw new IllegalArgumentException("file too large");
            }
        } catch (Exception e) {
            log.warn("Confirm failed for {}", photo.getObjectKey(), e);
            photo.setStatus(PhotoStatus.REJECTED);
            photoRepository.save(photo);
            throw new IllegalStateException("upload verification failed", e);
        }
        // TODO: здесь позже добавим magic bytes + re-encode
        photo.setStatus(PhotoStatus.VALIDATED);
        photoRepository.save(photo);
    }

    @Transactional(readOnly = true)
    public List<PhotoView> getPhotos(UUID petAdId) {
        return photoRepository.findByPetAdIdAndStatusOrderBySortOrderAsc(petAdId, PhotoStatus.VALIDATED)
                .stream()
                .map(p -> new PhotoView(p.getId(), presign(p.getObjectKey(), "GET",
                        props.getPresignGetExpiryHours(), TimeUnit.HOURS)))
                .toList();
    }

    @Transactional
    public void delete(UUID petAdId, UUID photoId) {
        PetPhoto photo = photoRepository.findByIdAndPetAdId(photoId, petAdId)
                .orElseThrow(() -> new NoSuchElementException("photo not found"));
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(props.getBucket()).object(photo.getObjectKey()).build());
        } catch (Exception e) {
            log.warn("MinIO delete failed for {}", photo.getObjectKey(), e);
        }
        photoRepository.delete(photo);
    }

    private String presign(String key, String method, int expiry, TimeUnit unit) {
        try {
            return minioPresignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(io.minio.http.Method.valueOf(method))
                    .bucket(props.getBucket()).object(key)
                    .expiry(expiry, unit).build());
        } catch (Exception e) {
            throw new IllegalStateException("presign failed", e);
        }
    }
}