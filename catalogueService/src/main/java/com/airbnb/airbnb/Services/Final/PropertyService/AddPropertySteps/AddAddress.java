package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;


import com.airbnb.airbnb.Entities.AddressEntity;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@Service
@AllArgsConstructor
public class AddAddress implements IStep {

    private final PropertyRepository propertyRepository;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId=(UUID) map.get("propertyId");
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property with Id: "+propertyId +" not found"));
        UUID hostId=(UUID) map.get("hostId");
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        AddressEntity address=AddressEntity.builder()
                .address(map.get("address").toString())
                .landmark(map.get("landmark").toString())
                .state(map.get("state").toString())
                .pinCode(map.get("pinCode").toString())
                .longitude(Double.parseDouble(map.get("longitude").toString()))
                .latitude(Double.parseDouble(map.get("latitude").toString()))
                .city(map.get("city").toString())
                .build();
        property.setAddress(address);
        propertyRepository.save(property);
        return true;
    }
}
