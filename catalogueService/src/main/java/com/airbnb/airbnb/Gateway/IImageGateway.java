package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface IImageGateway {

    @POST("/api/v1/images/internal/validate")
    public Call<ValidateImageResDTO> validateImageAndPublicId(@Body ValidateImageReqDTO dto);

    @DELETE("/api/v1/images/delete")
    public Call<ResponseBody> deleteImage(@Query("publicId") String publicId);
}
