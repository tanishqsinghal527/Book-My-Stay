package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.UploadImageReqDTO;
import com.ImageService.ImageService.DTO.UploadImageResDTO;
import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Enums.ImageStatusEnum;
import com.ImageService.ImageService.Exceptions.NotFoundException;
import com.ImageService.ImageService.Repository.ImageRepo;
import com.ImageService.ImageService.Utility.IImageUtility;
import com.cloudinary.Cloudinary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageService implements IImageService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
    private static final int MAX_DIMENSION = 10000;
    private static final long MAX_PIXELS = 50_000_000L;

    // Only advertise formats backed by standard Java 21 ImageIO readers (I03 — WebP omitted until plugin is added)
    private static final Map<String, Set<String>> MIME_TO_READER_FORMATS = Map.of(
            "image/jpeg", Set.of("jpeg", "jpg"),
            "image/png", Set.of("png"),
            "image/gif", Set.of("gif")
    );

    private final Cloudinary cloudinary;
    private final IImageUtility imageUtility;
    private final ImageRepo imageRepo;
    private final PlatformTransactionManager transactionManager;

    private String getHash(MultipartFile file) {
        return imageUtility.calculateHash(file);
    }

    private String normalizeUploadId(String uploadId) {
        if (uploadId == null || uploadId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "uploadId is required");
        }
        return uploadId.trim();
    }

    private byte[] validateAndReadImage(UploadImageReqDTO dto) {
        if (dto == null || dto.getUploadType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "uploadId and uploadType are required");
        }
        normalizeUploadId(dto.getUploadId());
        MultipartFile file = dto.getMultipartFile();
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image file is required and cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image file size exceeds 10MB limit");
        }
        String contentType = file.getContentType();
        String normalizedMime = contentType != null ? contentType.toLowerCase(Locale.ROOT).trim() : "";
        Set<String> expectedFormats = MIME_TO_READER_FORMATS.get(normalizedMime);
        if (expectedFormats == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported image type: " + contentType);
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read uploaded image bytes", e);
        }
        // Inspect actual format & dimensions via ImageReader BEFORE full bitmap decode (I03)
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (iis == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image content");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unrecognized or invalid image bytes");
            }
            ImageReader reader = readers.next();
            try {
                String actualFormat = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!expectedFormats.contains(actualFormat)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Image content format '" + actualFormat + "' does not match declared MIME type '" + normalizedMime + "'");
                }
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                long pixels = (long) width * (long) height;
                if (width <= 0 || height <= 0 || width > MAX_DIMENSION || height > MAX_DIMENSION || pixels > MAX_PIXELS) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image dimensions exceed allowed limits");
                }
            } finally {
                reader.dispose();
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image content", e);
        }
        return bytes;
    }

    private record UploadClaimResult(boolean alreadyActive, ImageEntity entity) {
    }

    @Override
    public UploadImageResDTO uploadImage(UploadImageReqDTO dto) {
        byte[] bytes = validateAndReadImage(dto);
        String normalizedUploadId = normalizeUploadId(dto.getUploadId());
        String fileHash = getHash(dto.getMultipartFile());

        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        UploadClaimResult claimResult;
        try {
            // Phase 1: short committed transaction claims unique (fileHash, uploadId, uploadType) tuple (I01, I02)
            claimResult = tx.execute(status -> {
                ImageEntity existing = imageRepo.findByFileHashAndUploadIdAndUploadType(
                        fileHash, normalizedUploadId, dto.getUploadType());
                if (existing != null) {
                    if (existing.getStatus() == ImageStatusEnum.ACTIVE) {
                        return new UploadClaimResult(true, existing);
                    }
                    if (existing.getStatus() == ImageStatusEnum.PENDING) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "An identical upload is already in progress");
                    }
                }
                ImageEntity pending = imageRepo.saveAndFlush(ImageEntity.builder()
                        .fileHash(fileHash)
                        .uploadId(normalizedUploadId)
                        .uploadType(dto.getUploadType())
                        .publicId("pending-" + UUID.randomUUID())
                        .imageUrl("")
                        .status(ImageStatusEnum.PENDING)
                        .build());
                return new UploadClaimResult(false, pending);
            });
        } catch (DataIntegrityViolationException ex) {
            // Read winner in a brand-new clean transaction, never reusing the failed persistence context (I01)
            TransactionTemplate fresh = new TransactionTemplate(transactionManager);
            fresh.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            ImageEntity concurrent = fresh.execute(s ->
                    imageRepo.findByFileHashAndUploadIdAndUploadType(fileHash, normalizedUploadId, dto.getUploadType()));
            if (concurrent != null && concurrent.getStatus() == ImageStatusEnum.ACTIVE) {
                return UploadImageResDTO.builder()
                        .publicId(concurrent.getPublicId())
                        .imageUrl(concurrent.getImageUrl())
                        .build();
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Concurrent identical upload detected", ex);
        }

        if (claimResult != null && claimResult.alreadyActive()) {
            return UploadImageResDTO.builder()
                    .publicId(claimResult.entity().getPublicId())
                    .imageUrl(claimResult.entity().getImageUrl())
                    .build();
        }

        UUID claimedId = claimResult.entity().getId();
        String uploadedPublicId = null;
        try {
            // Phase 2: remote upload strictly outside DB transaction (I02)
            Map<?, ?> data = cloudinary.uploader().upload(bytes, Map.of());
            uploadedPublicId = data.get("public_id").toString();
            String secureUrl = data.get("secure_url").toString();

            // Phase 3: finalize record in a second committed transaction (I02)
            String finalPublicId = uploadedPublicId;
            tx.executeWithoutResult(status -> {
                ImageEntity pending = imageRepo.findById(claimedId)
                        .orElseThrow(() -> new IllegalStateException("Upload claim vanished: " + claimedId));
                pending.setPublicId(finalPublicId);
                pending.setImageUrl(secureUrl);
                pending.setStatus(ImageStatusEnum.ACTIVE);
                imageRepo.saveAndFlush(pending);
            });

            return UploadImageResDTO.builder()
                    .imageUrl(secureUrl)
                    .publicId(finalPublicId)
                    .build();
        } catch (Exception e) {
            if (uploadedPublicId != null) {
                try {
                    cloudinary.uploader().destroy(uploadedPublicId, Map.of());
                } catch (Exception cleanupEx) {
                    log.error("Failed to clean up orphaned Cloudinary asset publicId={}", uploadedPublicId, cleanupEx);
                }
            }
            try {
                TransactionTemplate cleanupTx = new TransactionTemplate(transactionManager);
                cleanupTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                cleanupTx.executeWithoutResult(s -> imageRepo.deleteById(claimedId));
            } catch (Exception dbCleanupEx) {
                log.error("Failed to clean up pending DB image claim id={}", claimedId, dbCleanupEx);
            }
            if (e instanceof IOException) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Image failed to upload", e);
            }
            throw e instanceof RuntimeException re ? re : new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Image upload failed", e);
        }
    }

    @Override
    public Map deleteImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "publicId is required");
        }
        String trimmedPublicId = publicId.trim();
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        // Phase 1: commit DELETE_PENDING before remote call so validation stops accepting it immediately (I02)
        UUID imageId = tx.execute(status -> {
            ImageEntity image = imageRepo.findByPublicId(trimmedPublicId);
            if (image == null) {
                throw new NotFoundException("Image with publicId " + trimmedPublicId + " not found");
            }
            image.setStatus(ImageStatusEnum.DELETE_PENDING);
            imageRepo.saveAndFlush(image);
            return image.getId();
        });

        // Phase 2: remote destroy outside DB transaction (I02)
        Map data;
        try {
            data = cloudinary.uploader().destroy(trimmedPublicId, Map.of());
        } catch (IOException e) {
            log.error("Cloudinary delete failed for publicId={}; row remains DELETE_PENDING for reconciliation", trimmedPublicId, e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to delete image", e);
        }
        Object result = data != null ? data.get("result") : null;
        String resultStr = result != null ? result.toString() : "";
        if (!"ok".equalsIgnoreCase(resultStr) && !"not found".equalsIgnoreCase(resultStr)) {
            log.error("Unexpected Cloudinary destroy result '{}' for publicId={}; row remains DELETE_PENDING", resultStr, trimmedPublicId);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to delete image from Cloudinary");
        }

        // Phase 3: remove DB record in a second committed transaction (remote destroy already succeeded)
        tx.executeWithoutResult(status -> imageRepo.deleteById(imageId));
        return data;
    }
}
