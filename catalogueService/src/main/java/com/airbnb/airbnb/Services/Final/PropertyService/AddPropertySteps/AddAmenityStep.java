package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.Entities.AmenityEntity;
import com.airbnb.airbnb.Entities.PropertyAmenitiesEntity;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.AmenityRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Services.Final.AmenityService.AmenityService;
import com.airbnb.airbnb.Util.PropertyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddAmenityStep implements IStep {

    private final PropertyRepository propertyRepository;
    private final AmenityRepository amenityRepository;
    private final PropertyUtil propertyUtil;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        List<UUID> amenityIds=(List<UUID>) (map.get("amenityIds"));
        UUID propertyId=(UUID) (map.get("propertyId"));
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with Id " + propertyId + " not found "));
        UUID hostId=(UUID) map.get("hostId");
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        List<AmenityEntity> amenities =amenityRepository.findAllById(amenityIds);
        propertyUtil.checkAmenity(amenities, amenityIds.size(), AmenityTypeEnums.PROPERTY_AMENITY);
        List<PropertyAmenitiesEntity> propertyAmenitiesEntities=new ArrayList<>();
        for(AmenityEntity amenity:amenities){
            propertyAmenitiesEntities.add(PropertyAmenitiesEntity.builder()
                    .amenity(amenity)
                    .property(property)
                    .build());
        }
        if(property.getPropertyAmenities()==null){
            property.setPropertyAmenities(new ArrayList<>());
        }
        property.getPropertyAmenities().clear();
        property.getPropertyAmenities().addAll(propertyAmenitiesEntities);
        propertyRepository.save(property);
        return true;
    }
}
