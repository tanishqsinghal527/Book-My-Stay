package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;

public interface IImageServiceGateway {

    public ValidateImageResDTO validateImageAndPublicId(String imageURL, String publicId);

    default ValidateImageResDTO validateImageAndPublicId(String imageURL, String publicId, String uploadId, String uploadType) {
        return validateImageAndPublicId(imageURL, publicId);
    }

    public void deleteImageByPublicId(String publicId);
}
