package com.airbnb.airbnb.Util;

import com.airbnb.airbnb.Entities.AmenityEntity;
import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.MisMatchException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class PropertyUtil {

    public void checkLicenceExpiryDate(LocalDate expiryDate){
        if(expiryDate==null || expiryDate.isBefore(LocalDate.now())){
            throw new InvalidException("Invalid Expiry Date of Licence");
        }
    }

    public void checkAmenity(List<AmenityEntity> amenities, List<UUID> requestedAmenityIds, AmenityTypeEnums type){
        if (requestedAmenityIds == null || requestedAmenityIds.isEmpty()) {
            throw new InvalidException("Amenity IDs are required");
        }
        if (new HashSet<>(requestedAmenityIds).size() != requestedAmenityIds.size()) {
            throw new InvalidException("Duplicate amenity IDs are not allowed");
        }
        checkAmenity(amenities, requestedAmenityIds.size(), type);
    }

    public void checkAmenity(List<AmenityEntity> amenities, int size, AmenityTypeEnums type){
        if(amenities.isEmpty() || amenities.size()!=size){
            throw new NotFoundException("Either Amenity don't exist in the db or Amenity Mismatch Happened");
        }
        for(AmenityEntity amenity:amenities){
            if(amenity.getAmenityType()!=type){
                throw new MisMatchException("Amenity type mismatch: expected " + type);
            }
        }
    }
}
