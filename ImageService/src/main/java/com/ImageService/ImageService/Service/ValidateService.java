package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.ValidateImageResDTO;
import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Enums.UploadTypeEnum;
import com.ImageService.ImageService.Repository.ImageRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Base64;

@Service
@RequiredArgsConstructor
@Slf4j
public class ValidateService implements IValidateService {

    private final ImageRepo imageRepo;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${CloudinaryCloudName}")
    private String cloudName;

    @Value("${CloudinaryApiKey}")
    private String apiKey;

    @Value("${CloudinaryApiSecret}")
    private String apiSecret;

    @Override
    public ValidateImageResDTO valideImageUrlAndPublicid(String imageUrl, String publicId) {
        return valideImageUrlAndPublicid(imageUrl, publicId, null, null);
    }

    @Override
    public ValidateImageResDTO valideImageUrlAndPublicid(String imageUrl, String publicId, String uploadId, UploadTypeEnum uploadType) {
        if (imageUrl == null || imageUrl.isBlank() || publicId == null || publicId.isBlank()) {
            return ValidateImageResDTO.builder()
                    .isExist(false)
                    .message("Both imageUrl and publicId are required")
                    .build();
        }

        ImageEntity record = imageRepo.findByPublicId(publicId.trim());
        if (record == null || record.getStatus() != com.ImageService.ImageService.Enums.ImageStatusEnum.ACTIVE) {
            return ValidateImageResDTO.builder()
                    .isExist(false)
                    .message("Image with publicId does not exist or is no longer active")
                    .build();
        }
        if (!record.getImageUrl().equals(imageUrl)) {
            return ValidateImageResDTO.builder()
                    .isExist(false)
                    .message("imageUrl and publicId do not belong to the same uploaded image")
                    .build();
        }
        if (uploadId != null && !uploadId.isBlank() && !uploadId.equals(record.getUploadId())) {
            return ValidateImageResDTO.builder()
                    .isExist(false)
                    .message("Image does not belong to the expected uploadId")
                    .build();
        }
        if (uploadType != null && uploadType != record.getUploadType()) {
            return ValidateImageResDTO.builder()
                    .isExist(false)
                    .message("Image uploadType does not match expected type")
                    .build();
        }

        boolean isImageExist = validateImageURL(record.getImageUrl());
        boolean isPublicIdExist = validatePublicId(record.getPublicId());
        boolean isExist = true;
        String message;
        if (!isImageExist && !isPublicIdExist) {
            isExist = false;
            message = "Both publicId and imageUrl don't exist in cloudinary";
        } else if (!isImageExist) {
            isExist = false;
            message = "imageUrl doesn't exist in cloudinary";
        } else if (!isPublicIdExist) {
            isExist = false;
            message = "publicId doesn't exist in cloudinary";
        } else {
            message = "both exist in the cloudinary";
        }
        return ValidateImageResDTO.builder()
                .isExist(isExist)
                .message(message)
                .build();
    }

    private boolean validatePublicId(String publicId) {
        try {
            String url = "https://api.cloudinary.com/v1_1/" + cloudName + "/resources/image/upload/" + publicId;
            HttpHeaders headers = new HttpHeaders();
            String auth = apiKey + ":" + apiSecret;
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
            headers.set("Authorization", "Basic " + encodedAuth);

            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            return response.getStatusCode() == HttpStatus.OK;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (Exception e) {
            log.error("Cloudinary API check failed for publicId {}", publicId, e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cloudinary API check failed", e);
        }
    }

    private boolean validateImageURL(String imageUrl) {
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    imageUrl, HttpMethod.GET, HttpEntity.EMPTY, String.class
            );
            return response.getStatusCode() == HttpStatus.OK;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (Exception e) {
            log.error("Failed to verify imageUrl {}", imageUrl, e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Failed to check image existence", e);
        }
    }
}
