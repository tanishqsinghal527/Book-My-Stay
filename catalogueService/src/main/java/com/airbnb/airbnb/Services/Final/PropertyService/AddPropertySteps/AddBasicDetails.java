package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;


import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Util.PropertyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddBasicDetails implements IStep {

    private final PropertyRepository propertyRepository;
    private final PropertyUtil propertyUtil;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        LocalDate licenceExpiryDate=LocalDate.parse(map.get("licenceExpiryDate").toString());
        LocalTime checkInTime=LocalTime.parse(map.get("checkInTime").toString());
        LocalTime checkOutTime=LocalTime.parse(map.get("checkOutTime").toString());
        UUID propertyId =UUID.fromString(map.get("propertyId").toString());
        propertyUtil.checkLicenceExpiryDate(licenceExpiryDate);
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property with Id: "+propertyId +" not found"));
        UUID hostId=(UUID) map.get("hostId");
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        property.setPropertyName(map.get("propertyName").toString());
        property.setPropertyDescription(map.get("propertyDescription").toString());
        property.setLicenceNum(map.get("licenceNum").toString());
        property.setLicenceExpiryDate(licenceExpiryDate);
        property.setCheckInTime(checkInTime);
        property.setCheckOutTime(checkOutTime);
        propertyRepository.save(property);
        return true;
    }

}
