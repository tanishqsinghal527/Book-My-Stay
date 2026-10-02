package com.ImageService.ImageService.Repository;

import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Enums.UploadTypeEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ImageRepo extends JpaRepository<ImageEntity, UUID> {

    ImageEntity findByFileHashAndUploadIdAndUploadType(String fileHash, String uploadId, UploadTypeEnum uploadType);
    ImageEntity findByPublicId(String publicId);
}
