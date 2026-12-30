package com.booking.booking.Gateway;

import com.booking.booking.DTO.PropertyResDTO;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

import java.util.UUID;

public interface IPropertyGateway {

    @GET("/api/v1/catalogue/internal/properties/{propertyId}")
    public Call<PropertyResDTO> getPropertyById(@Path("propertyId") UUID propertyId);
}
