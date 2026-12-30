package com.ImageService.ImageService;

import com.ImageService.ImageService.DTO.UploadImageReqDTO;
import com.ImageService.ImageService.DTO.UploadImageResDTO;
import com.ImageService.ImageService.DTO.ValidateImageResDTO;
import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Enums.ImageStatusEnum;
import com.ImageService.ImageService.Enums.UploadTypeEnum;
import com.ImageService.ImageService.Repository.ImageRepo;
import com.ImageService.ImageService.Service.ImageService;
import com.ImageService.ImageService.Service.ValidateService;
import com.ImageService.ImageService.Utility.IImageUtility;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ValidateServiceFixesTest {

    private static PlatformTransactionManager trackingTxManager(AtomicInteger commits, List<Integer> propagations) {
        return new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                propagations.add(definition.getPropagationBehavior());
                return new SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) {
                commits.incrementAndGet();
            }

            @Override
            public void rollback(TransactionStatus status) {
            }
        };
    }

    private static byte[] tinyPngBytes() throws IOException {
        BufferedImage img = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(img, "png", out));
        return out.toByteArray();
    }

    @Test
    void rejectsMismatchedUrlOrUploadIdOrUploadType() {
        ImageRepo repo = mock(ImageRepo.class);
        ValidateService service = new ValidateService(repo);

        ImageEntity record = ImageEntity.builder()
                .publicId("pub-1")
                .imageUrl("https://res.cloudinary.com/demo/image/upload/pub-1.jpg")
                .uploadId("prop-1")
                .uploadType(UploadTypeEnum.PROPERTY)
                .status(ImageStatusEnum.ACTIVE)
                .build();
        when(repo.findByPublicId("pub-1")).thenReturn(record);

        assertFalse(service.valideImageUrlAndPublicid(
                "https://res.cloudinary.com/demo/image/upload/other.jpg", "pub-1", "prop-1", UploadTypeEnum.PROPERTY).isExist());
        assertFalse(service.valideImageUrlAndPublicid(
                record.getImageUrl(), "pub-1", "prop-2", UploadTypeEnum.PROPERTY).isExist());
        assertFalse(service.valideImageUrlAndPublicid(
                record.getImageUrl(), "pub-1", "prop-1", UploadTypeEnum.ROOM).isExist());

        when(repo.findByPublicId("missing")).thenReturn(null);
        assertFalse(service.valideImageUrlAndPublicid(
                "https://example.com/a.jpg", "missing", "prop-1", UploadTypeEnum.PROPERTY).isExist());
    }

    @Test
    void uploadRejectsUnsupportedMimeMismatchedFormatWebpAndInvalidBytes() throws Exception {
        AtomicInteger commits = new AtomicInteger();
        List<Integer> props = new ArrayList<>();
        ImageService imageService = new ImageService(
                mock(Cloudinary.class), mock(IImageUtility.class), mock(ImageRepo.class), trackingTxManager(commits, props));

        MockMultipartFile pdfFile = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[]{1, 2, 3});
        assertThrows(ResponseStatusException.class, () ->
                imageService.uploadImage(UploadImageReqDTO.builder().uploadId("prop-1").uploadType(UploadTypeEnum.PROPERTY).multipartFile(pdfFile).build()));

        // WebP is rejected honestly since standard Java 21 runtime has no WebP ImageIO plugin (I03)
        MockMultipartFile webpFile = new MockMultipartFile("file", "pic.webp", "image/webp", new byte[]{1, 2, 3, 4});
        assertThrows(ResponseStatusException.class, () ->
                imageService.uploadImage(UploadImageReqDTO.builder().uploadId("prop-1").uploadType(UploadTypeEnum.PROPERTY).multipartFile(webpFile).build()));

        // Real PNG bytes disguised as image/jpeg must be rejected (I03)
        MockMultipartFile mislabeledPng = new MockMultipartFile("file", "fake.jpg", "image/jpeg", tinyPngBytes());
        ResponseStatusException mismatch = assertThrows(ResponseStatusException.class, () ->
                imageService.uploadImage(UploadImageReqDTO.builder().uploadId("prop-1").uploadType(UploadTypeEnum.PROPERTY).multipartFile(mislabeledPng).build()));
        assertEquals(HttpStatus.BAD_REQUEST, mismatch.getStatusCode());

        // Plain text claiming image/jpeg rejected (I03)
        MockMultipartFile fakeJpg = new MockMultipartFile("file", "fake.jpg", "image/jpeg", "not-actually-an-image".getBytes());
        assertThrows(ResponseStatusException.class, () ->
                imageService.uploadImage(UploadImageReqDTO.builder().uploadId(" prop-1 ").uploadType(UploadTypeEnum.PROPERTY).multipartFile(fakeJpg).build()));
    }

    @Test
    void uploadCommitsClaimBeforeRemoteCallAndRecoversDuplicateInFreshTransaction() throws Exception {
        Cloudinary cloudinary = mock(Cloudinary.class);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        ImageRepo repo = mock(ImageRepo.class);
        IImageUtility util = mock(IImageUtility.class);
        when(util.calculateHash(any())).thenReturn("hash-1");

        AtomicInteger commits = new AtomicInteger();
        List<Integer> props = new ArrayList<>();
        ImageService service = new ImageService(cloudinary, util, repo, trackingTxManager(commits, props));

        UUID pendingId = UUID.randomUUID();
        ImageEntity pending = ImageEntity.builder().id(pendingId).fileHash("hash-1").uploadId("prop-1")
                .uploadType(UploadTypeEnum.PROPERTY).status(ImageStatusEnum.PENDING).build();
        when(repo.findByFileHashAndUploadIdAndUploadType("hash-1", "prop-1", UploadTypeEnum.PROPERTY)).thenReturn(null);
        when(repo.saveAndFlush(any(ImageEntity.class))).thenReturn(pending);
        when(repo.findById(pendingId)).thenReturn(Optional.of(pending));
        when(uploader.upload(any(byte[].class), any())).thenAnswer(inv -> {
            // Phase 1 claim MUST already be committed before remote Cloudinary call (I02)
            assertEquals(1, commits.get());
            return Map.of("public_id", "pub-ok", "secure_url", "https://res.cloudinary.com/demo/pub-ok.png");
        });

        MockMultipartFile png = new MockMultipartFile("file", "ok.png", "image/png", tinyPngBytes());
        UploadImageResDTO res = service.uploadImage(UploadImageReqDTO.builder()
                .uploadId("  prop-1  ").uploadType(UploadTypeEnum.PROPERTY).multipartFile(png).build());
        assertEquals("pub-ok", res.getPublicId());
        assertEquals(2, commits.get()); // claim commit + finalize commit

        // Concurrent duplicate flush failure reads winner in REQUIRES_NEW clean transaction (I01)
        ImageEntity winner = ImageEntity.builder().publicId("pub-win").imageUrl("https://cdn/win.png")
                .status(ImageStatusEnum.ACTIVE).build();
        when(repo.findByFileHashAndUploadIdAndUploadType("hash-1", "prop-1", UploadTypeEnum.PROPERTY))
                .thenReturn(null, winner);
        when(repo.saveAndFlush(any(ImageEntity.class))).thenThrow(new DataIntegrityViolationException("dup"));
        props.clear();
        UploadImageResDTO replay = service.uploadImage(UploadImageReqDTO.builder()
                .uploadId("prop-1").uploadType(UploadTypeEnum.PROPERTY).multipartFile(png).build());
        assertEquals("pub-win", replay.getPublicId());
        assertTrue(props.contains(TransactionDefinition.PROPAGATION_REQUIRES_NEW));
    }

    @Test
    void deleteCommitsDeletePendingBeforeCloudinaryAndRejectsNonActiveValidation() throws Exception {
        Cloudinary cloudinary = mock(Cloudinary.class);
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        ImageRepo repo = mock(ImageRepo.class);
        ValidateService validateService = new ValidateService(repo);

        AtomicInteger commits = new AtomicInteger();
        List<Integer> props = new ArrayList<>();
        ImageService service = new ImageService(cloudinary, mock(IImageUtility.class), repo, trackingTxManager(commits, props));

        UUID imgId = UUID.randomUUID();
        ImageEntity img = ImageEntity.builder().id(imgId).publicId("pub-del")
                .imageUrl("https://res.cloudinary.com/demo/pub-del.png")
                .uploadId("prop-1").uploadType(UploadTypeEnum.PROPERTY).status(ImageStatusEnum.ACTIVE).build();
        when(repo.findByPublicId("pub-del")).thenReturn(img);
        when(uploader.destroy(eq("pub-del"), any())).thenAnswer(inv -> {
            assertEquals(ImageStatusEnum.DELETE_PENDING, img.getStatus());
            assertEquals(1, commits.get());
            throw new IOException("cloudinary down");
        });

        ResponseStatusException err = assertThrows(ResponseStatusException.class, () -> service.deleteImage("pub-del"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, err.getStatusCode());
        // Row stays DELETE_PENDING and validation rejects it (I02)
        assertFalse(validateService.valideImageUrlAndPublicid(img.getImageUrl(), "pub-del", "prop-1", UploadTypeEnum.PROPERTY).isExist());
        verify(repo, never()).deleteById(imgId);
    }
}
