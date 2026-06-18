package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;


import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddTypeStep implements IStep{

    private final PropertyRepository propertyRepository;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId=(UUID) map.get("propertyId");
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException( "Property Not Found with id: "+propertyId));
        UUID hostId=(UUID) map.get("hostId");
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        property.setPropertyType(PropertyTypeEnums.valueOf(map.get("propertyType").toString()));
        propertyRepository.save(property);
        return true;
    }
}
