package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.ValidateImageResDTO;

public interface IValidateService {

    public ValidateImageResDTO valideImageUrlAndPublicid(String imageUrl, String publicId);
    }
