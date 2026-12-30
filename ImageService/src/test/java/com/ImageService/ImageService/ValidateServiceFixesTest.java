package com.ImageService.ImageService;

import com.ImageService.ImageService.DTO.ValidateImageResDTO;
import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Enums.UploadTypeEnum;
import com.ImageService.ImageService.Repository.ImageRepo;
import com.ImageService.ImageService.Service.ValidateService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ValidateServiceFixesTest {

    @Test
    void rejectsMismatchedUrlOrUploadIdOrUploadType() {
        ImageRepo repo = mock(ImageRepo.class);
        ValidateService service = new ValidateService(repo);

        ImageEntity record = ImageEntity.builder()
                .publicId("pub-1")
                .imageUrl("https://res.cloudinary.com/demo/image/upload/pub-1.jpg")
                .uploadId("prop-1")
                .uploadType(UploadTypeEnum.PROPERTY)
                .build();
        when(repo.findByPublicId("pub-1")).thenReturn(record);

        ValidateImageResDTO wrongUrl = service.valideImageUrlAndPublicid(
                "https://res.cloudinary.com/demo/image/upload/other.jpg", "pub-1", "prop-1", UploadTypeEnum.PROPERTY);
        assertFalse(wrongUrl.isExist());

        ValidateImageResDTO wrongUploadId = service.valideImageUrlAndPublicid(
                record.getImageUrl(), "pub-1", "prop-2", UploadTypeEnum.PROPERTY);
        assertFalse(wrongUploadId.isExist());

        ValidateImageResDTO wrongType = service.valideImageUrlAndPublicid(
                record.getImageUrl(), "pub-1", "prop-1", UploadTypeEnum.ROOM);
        assertFalse(wrongType.isExist());

        when(repo.findByPublicId("missing")).thenReturn(null);
        ValidateImageResDTO missing = service.valideImageUrlAndPublicid(
                "https://example.com/a.jpg", "missing", "prop-1", UploadTypeEnum.PROPERTY);
        assertFalse(missing.isExist());
    }

    @Test
    void uploadRejectsUnsupportedContentTypeAndBlankUploadId() {
        com.ImageService.ImageService.Service.ImageService imageService =
                new com.ImageService.ImageService.Service.ImageService(
                        mock(com.cloudinary.Cloudinary.class),
                        mock(com.ImageService.ImageService.Utility.IImageUtility.class),
                        mock(ImageRepo.class));

        org.springframework.mock.web.MockMultipartFile pdfFile =
                new org.springframework.mock.web.MockMultipartFile(
                        "file", "doc.pdf", "application/pdf", new byte[]{1, 2, 3});

        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                imageService.uploadImage(com.ImageService.ImageService.DTO.UploadImageReqDTO.builder()
                        .uploadId("prop-1")
                        .uploadType(UploadTypeEnum.PROPERTY)
                        .multipartFile(pdfFile)
                        .build()));

        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                imageService.uploadImage(com.ImageService.ImageService.DTO.UploadImageReqDTO.builder()
                        .uploadId(" ")
                        .uploadType(UploadTypeEnum.PROPERTY)
                        .multipartFile(pdfFile)
                        .build()));
    }

    @Test
    void rejectsNonActiveImagesAndSpoofedImageBytes() {
        ImageRepo repo = mock(ImageRepo.class);
        ValidateService validateService = new ValidateService(repo);
        ImageEntity deleting = ImageEntity.builder()
                .publicId("pub-del")
                .imageUrl("https://res.cloudinary.com/demo/image/upload/pub-del.png")
                .uploadId("prop-1")
                .uploadType(UploadTypeEnum.PROPERTY)
                .status(com.ImageService.ImageService.Enums.ImageStatusEnum.DELETE_PENDING)
                .build();
        when(repo.findByPublicId("pub-del")).thenReturn(deleting);
        assertFalse(validateService.valideImageUrlAndPublicid(
                deleting.getImageUrl(), "pub-del", "prop-1", UploadTypeEnum.PROPERTY).isExist());

        com.ImageService.ImageService.Service.ImageService imageService =
                new com.ImageService.ImageService.Service.ImageService(
                        mock(com.cloudinary.Cloudinary.class),
                        mock(com.ImageService.ImageService.Utility.IImageUtility.class),
                        repo);

        // Claimed image/jpeg with plain text payload must be rejected by ImageIO inspection (I02)
        org.springframework.mock.web.MockMultipartFile fakeJpg =
                new org.springframework.mock.web.MockMultipartFile(
                        "file", "fake.jpg", "image/jpeg", "not-actually-an-image".getBytes());
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                imageService.uploadImage(com.ImageService.ImageService.DTO.UploadImageReqDTO.builder()
                        .uploadId(" prop-1 ")
                        .uploadType(UploadTypeEnum.PROPERTY)
                        .multipartFile(fakeJpg)
                        .build()));
    }
}
