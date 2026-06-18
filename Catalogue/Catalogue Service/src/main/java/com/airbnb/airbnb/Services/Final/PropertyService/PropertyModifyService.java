package com.airbnb.airbnb.Services.Final.PropertyService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyBasicDetailsReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyImagesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyTypeReqDTO;

import com.airbnb.airbnb.Enums.*;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.IStep;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;


@RequiredArgsConstructor
@Service
@Slf4j
public class PropertyModifyService implements IPropertyModifyService{

    private final HashMap<String, IStep> propertyStepObject;
    private final IVerificationService verificationService;

    @Override
    @Transactional
    public String modifyPropertyType(UUID hostId,UUID propertyId, AddPropertyTypeReqDTO dto){
        HashMap<String,Object> map=new HashMap<>();
        map.put("propertyId",propertyId);
        // doing step
        map.put("propertyType",dto.getPropertyType());
        map.put("hostId",hostId);
        IStep step2=propertyStepObject.get("TYPE");
        step2.execute(map);
        changePropertyVerificationStatus(propertyId,VerificationStatusEnums.PENDING);
        return "Property Type modified to: "+dto.getPropertyType() ;
    }

    @Override
    @Transactional
    public String modifyPropertyBasicDetails(UUID hostId,UUID propertyId, AddPropertyBasicDetailsReqDTO dto) {
        HashMap<String,Object> map=new HashMap<>();
//        map.put("hostId",hostId);
        map.put("propertyId",propertyId);
        map.put("propertyName",dto.getPropertyName());
        map.put("propertyDescription",dto.getPropertyDescription());
        map.put("licenceNum",dto.getLicenceNum());
        map.put("licenceExpiryDate",dto.getLicenceExpiryDate());
        map.put("checkInTime",dto.getCheckInTime());
        map.put("checkOutTime",dto.getCheckOutTime());
        map.put("hostId",hostId);
        // doing step
        IStep step2=propertyStepObject.get("BASIC_DETAILS");
        step2.execute(map);
        changePropertyVerificationStatus(propertyId,VerificationStatusEnums.PENDING);
        return "Details modified Successfully..";
    }

    @Override
    @Transactional
    public String modifyPropertyAddress(UUID hostId,UUID propertyId, AddAddressReqDTO dto) {
        HashMap<String,Object> map=new HashMap<>();
        map.put("propertyId",propertyId);
        map.put("address",dto.getAddress());
        map.put("landmark",dto.getLandmark());
        map.put("state",dto.getState());
        map.put("pinCode",dto.getPinCode());
        map.put("longitude",dto.getLongitude());
        map.put("latitude",dto.getLatitude());
        map.put("city",dto.getCity());
        map.put("hostId",hostId);
        // doing step
        IStep step2=propertyStepObject.get("ADDRESS");
        step2.execute(map);
        changePropertyVerificationStatus(propertyId,VerificationStatusEnums.PENDING);
        return "Address modified Successfully";
    }

    @Override
    @Transactional
    public String modifyPropertyAmenities(UUID hostId,UUID propertyId, AddAmenitiesReqDTO dto){
        HashMap<String,Object> map=new HashMap<>();
        map.put("propertyId",propertyId);
        map.put("amenityIds",dto.getAmenityIds());
        map.put("hostId",hostId);
        // doing step
        IStep step2=propertyStepObject.get("ADD_AMENITY");
        step2.execute(map);
        changePropertyVerificationStatus(propertyId,VerificationStatusEnums.PENDING);
        return "Amenities modified Successfully. Move to next Step";
    }

    @Override
    @Transactional
    public String modifyPropertyImages(UUID hostId,UUID propertyId, AddPropertyImagesReqDTO dto) {
        HashMap<String,Object> map=new HashMap<>();
        map.put("propertyId",propertyId);
        map.put("hostId",hostId);
        map.put("propertyImagesURL",dto.getPropertyImageReqDTOS());
        map.put("thumbnailImageURL",dto.getThumbnailImageURL());
        map.put("thumbnailImagePublicId",dto.getThumbnailImagePublicId());
        map.put("licenceImagePublicId",dto.getLicenceImagePublicId());
        map.put("licenceImageURL",dto.getLicenceImageURL());
        // doing step
        IStep step2=propertyStepObject.get("IMAGES");
        step2.execute(map);
//      modifying property can lead to re-verification and changing verification status will also remove it from the elastic search and redis
        changePropertyVerificationStatus(propertyId,VerificationStatusEnums.PENDING);
        return "Images modified successfully";
    }


    @Override
    @Transactional
    public String cancelPropertyRegistration(UUID hostId,UUID registrationId){
        HashMap<String,Object> map=new HashMap<>();
        map.put("registrationId",registrationId);
        map.put("hostId",hostId);
        IStep cancelRegistrationObj=propertyStepObject.get("CANCEL_REGISTRATION");
        boolean isCancelled=cancelRegistrationObj.execute(map);
        if(!isCancelled){
            return "Registration already completed. So can't cancel it.";
        }
        return "Registration Cancelled Successfully";
    }


   // we had used cascade in property entity so deleting a property will also delete  its room, amenities etc
   // deleting property by id will call the availability service to delete its room from availability
    @Override
    @Transactional
    public String deletePropertyById(UUID hostId,UUID propertyId){
        HashMap<String,Object> map=new HashMap<>();
        map.put("propertyId",propertyId);
        map.put("hostId",hostId);
        IStep deletePropertyObj=propertyStepObject.get("DELETE_PROPERTY");
        deletePropertyObj.execute(map);
        return "Property with id: "+propertyId+" deleted successfully";
    }

    private void changePropertyVerificationStatus(UUID propertyId,VerificationStatusEnums verificationStatus){
        verificationService.changePropertyVerificationStatus(propertyId,verificationStatus);
    }

}
