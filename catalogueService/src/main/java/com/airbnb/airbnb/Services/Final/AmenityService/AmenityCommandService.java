package com.airbnb.airbnb.Services.Final.AmenityService;

import com.airbnb.airbnb.Enums.AmenityTypeEnums;

import java.util.UUID;

public interface AmenityCommandService {

    public String addAmenity(String amenityName, AmenityTypeEnums amenityType);

    public String deleteAmenity(UUID amenityId);

}
