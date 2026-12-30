package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.UploadImageReqDTO;
import com.ImageService.ImageService.DTO.UploadImageResDTO;
import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Exceptions.NotFoundException;
import com.ImageService.ImageService.Repository.ImageRepo;
import com.ImageService.ImageService.Utility.IImageUtility;
import com.cloudinary.Cloudinary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageService implements IImageService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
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

    private void validateUploadRequest(UploadImageReqDTO dto) {
        if (dto == null || dto.getUploadId() == null || dto.getUploadId().isBlank() || dto.getUploadType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "uploadId and uploadType are required");
        }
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
    }

    @Override
    @Transactional
    public UploadImageResDTO uploadImage(UploadImageReqDTO dto) {
        validateUploadRequest(dto);
        String fileHash = getHash(dto.getMultipartFile());
        ImageEntity existing = imageRepo.findByFileHashAndUploadIdAndUploadType(
                fileHash, dto.getUploadId(), dto.getUploadType());
        if (existing != null) {
            return UploadImageResDTO.builder()
                    .publicId(existing.getPublicId())
                    .imageUrl(existing.getImageUrl())
                    .build();
        }
        try {
            Map<?, ?> data = cloudinary.uploader().upload(dto.getMultipartFile().getBytes(), Map.of());
            String publicId = data.get("public_id").toString();
            String secureUrl = data.get("secure_url").toString();
            ImageEntity entity = ImageEntity.builder()
                    .fileHash(fileHash)
                    .uploadId(dto.getUploadId().trim())
                    .uploadType(dto.getUploadType())
                    .publicId(publicId)
                    .imageUrl(secureUrl)
                    .build();
            imageRepo.save(entity);
            return UploadImageResDTO.builder()
                    .imageUrl(secureUrl)
                    .publicId(publicId)
                    .build();
        } catch (IOException e) {
            log.error("Cloudinary upload failed for uploadId={}", dto.getUploadId(), e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Image failed to upload", e);
        }
    }

    @Override
    @Transactional
    public Map deleteImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "publicId is required");
        }
        ImageEntity image = imageRepo.findByPublicId(publicId.trim());
        if (image == null) {
            throw new NotFoundException("Image with publicId " + publicId + " not found");
        }
        try {
            Map data = cloudinary.uploader().destroy(publicId.trim(), Map.of());
            Object result = data != null ? data.get("result") : null;
            String resultStr = result != null ? result.toString() : "";
            if (!"ok".equalsIgnoreCase(resultStr) && !"not found".equalsIgnoreCase(resultStr)) {
                log.error("Unexpected Cloudinary destroy result '{}' for publicId={}", resultStr, publicId);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to delete image from Cloudinary");
            }
            imageRepo.delete(image);
            return data;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (IOException e) {
            log.error("Cloudinary delete failed for publicId={}", publicId, e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to delete image", e);
        }
    }
}
