package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface IImageGateway {

    @POST("/api/v1/images/internal/validate")
    public Call<ValidateImageResDTO> validateImageAndPublicId(@Body ValidateImageReqDTO dto);
}
