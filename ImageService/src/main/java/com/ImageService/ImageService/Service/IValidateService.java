package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.ValidateImageResDTO;
import com.ImageService.ImageService.Enums.UploadTypeEnum;

public interface IValidateService {

    public ValidateImageResDTO valideImageUrlAndPublicid(String imageUrl, String publicId);

    default ValidateImageResDTO valideImageUrlAndPublicid(String imageUrl, String publicId, String uploadId, UploadTypeEnum uploadType) {
        return valideImageUrlAndPublicid(imageUrl, publicId);
    }
}
