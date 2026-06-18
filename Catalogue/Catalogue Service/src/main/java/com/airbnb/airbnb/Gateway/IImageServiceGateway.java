package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;

public interface IImageServiceGateway {

    public ValidateImageResDTO validateImageAndPublicId(String imageURL,String publicId);

    }
