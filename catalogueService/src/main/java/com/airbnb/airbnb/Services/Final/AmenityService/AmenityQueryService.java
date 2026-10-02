package com.airbnb.airbnb.Services.Final.AmenityService;

import com.airbnb.airbnb.DTO.AmenityResDTO;
import com.airbnb.airbnb.DTO.GetAllAmenitiesResDTO;

import java.util.UUID;

public interface AmenityQueryService {


    public GetAllAmenitiesResDTO getAllRoomAmenities();

    public GetAllAmenitiesResDTO getAllPropertyAmenities();


}
