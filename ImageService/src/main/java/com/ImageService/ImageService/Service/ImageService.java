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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageService implements IImageService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
    private static final int MAX_DIMENSION = 10000;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif"
    );

    private final Cloudinary cloudinary;
    private final IImageUtility imageUtility;
    private final ImageRepo imageRepo;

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
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported image type: " + contentType);
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read uploaded image bytes", e);
        }
        // Decode actual image bytes to reject spoofed MIME types (I03)
        try {
            BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(bytes));
            if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0
                    || decoded.getWidth() > MAX_DIMENSION || decoded.getHeight() > MAX_DIMENSION) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image content or dimensions");
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image content", e);
        }
        return bytes;
    }

    @Override
    @Transactional
    public UploadImageResDTO uploadImage(UploadImageReqDTO dto) {
        byte[] bytes = validateAndReadImage(dto);
        String normalizedUploadId = normalizeUploadId(dto.getUploadId());
        String fileHash = getHash(dto.getMultipartFile());

        ImageEntity existing = imageRepo.findByFileHashAndUploadIdAndUploadType(
                fileHash, normalizedUploadId, dto.getUploadType());
        if (existing != null) {
            if (existing.getStatus() == ImageStatusEnum.ACTIVE) {
                return UploadImageResDTO.builder()
                        .publicId(existing.getPublicId())
                        .imageUrl(existing.getImageUrl())
                        .build();
            }
            if (existing.getStatus() == ImageStatusEnum.PENDING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "An identical upload is already in progress");
            }
        }

        // Claim unique tuple before remote upload (I01)
        String placeholderPublicId = "pending-" + UUID.randomUUID();
        ImageEntity claimed;
        try {
            claimed = imageRepo.saveAndFlush(ImageEntity.builder()
                    .fileHash(fileHash)
                    .uploadId(normalizedUploadId)
                    .uploadType(dto.getUploadType())
                    .publicId(placeholderPublicId)
                    .imageUrl("")
                    .status(ImageStatusEnum.PENDING)
                    .build());
        } catch (DataIntegrityViolationException ex) {
            ImageEntity concurrent = imageRepo.findByFileHashAndUploadIdAndUploadType(
                    fileHash, normalizedUploadId, dto.getUploadType());
            if (concurrent != null && concurrent.getStatus() == ImageStatusEnum.ACTIVE) {
                return UploadImageResDTO.builder()
                        .publicId(concurrent.getPublicId())
                        .imageUrl(concurrent.getImageUrl())
                        .build();
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Concurrent identical upload detected", ex);
        }

        String uploadedPublicId = null;
        try {
            Map<?, ?> data = cloudinary.uploader().upload(bytes, Map.of());
            uploadedPublicId = data.get("public_id").toString();
            String secureUrl = data.get("secure_url").toString();
            claimed.setPublicId(uploadedPublicId);
            claimed.setImageUrl(secureUrl);
            claimed.setStatus(ImageStatusEnum.ACTIVE);
            imageRepo.saveAndFlush(claimed);
            return UploadImageResDTO.builder()
                    .imageUrl(secureUrl)
                    .publicId(uploadedPublicId)
                    .build();
        } catch (Exception e) {
            // Compensate remote asset if DB persistence failed after Cloudinary upload (I02)
            if (uploadedPublicId != null) {
                try {
                    cloudinary.uploader().destroy(uploadedPublicId, Map.of());
                } catch (Exception cleanupEx) {
                    log.error("Failed to clean up orphaned Cloudinary asset publicId={}", uploadedPublicId, cleanupEx);
                }
            }
            imageRepo.delete(claimed);
            if (e instanceof IOException) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Image failed to upload", e);
            }
            throw e instanceof RuntimeException re ? re : new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Image upload failed", e);
        }
    }

    @Override
    @Transactional
    public Map deleteImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "publicId is required");
        }
        String trimmedPublicId = publicId.trim();
        ImageEntity image = imageRepo.findByPublicId(trimmedPublicId);
        if (image == null) {
            throw new NotFoundException("Image with publicId " + trimmedPublicId + " not found");
        }
        // Mark DELETE_PENDING before remote call so validation stops accepting it (I02)
        image.setStatus(ImageStatusEnum.DELETE_PENDING);
        imageRepo.saveAndFlush(image);
        try {
            Map data = cloudinary.uploader().destroy(trimmedPublicId, Map.of());
            Object result = data != null ? data.get("result") : null;
            String resultStr = result != null ? result.toString() : "";
            if (!"ok".equalsIgnoreCase(resultStr) && !"not found".equalsIgnoreCase(resultStr)) {
                log.error("Unexpected Cloudinary destroy result '{}' for publicId={}", resultStr, trimmedPublicId);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to delete image from Cloudinary");
            }
            imageRepo.delete(image);
            return data;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException e) {
            log.error("Cloudinary delete failed for publicId={}", trimmedPublicId, e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to delete image", e);
        }
    }
}
