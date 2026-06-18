package com.airbnb.airbnb.Services.Final.PropertyService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyBasicDetailsReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyImagesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyTypeReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.ResDTO.AddPropertyResDTO;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.IStep;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddPropertyService implements  IAddPropertyService{

    private final HashMap<String, IStep> propertyStepObject;

    @Override
    @Transactional
    public AddPropertyResDTO addNewProperty(UUID hostId, AddPropertyTypeReqDTO dto){
        HashMap<String,Object> map=new HashMap<>();
        map.put("hostId",hostId);
        IStep step1=propertyStepObject.get("ADD_NEW_PROPERTY");
        step1.execute(map);
        map.put("currStepName", RegistrationStepEnums.ADD_NEW_PROPERTY);
        IStep step2=propertyStepObject.get("PLAN_NEXT_STEP");
        step2.execute(map);
         addPropertyType(map,dto);
         UUID propertyId=(UUID) map.get("propertyId");
         return AddPropertyResDTO.builder()
                 .propertyId(propertyId)
                 .hostId(hostId)
                 .build();
    }

    @Transactional
    private String addPropertyType(HashMap<String,Object> map, AddPropertyTypeReqDTO dto){
        // Check weather step exist or not
        map.put("currStepName",RegistrationStepEnums.TYPE);
        IStep checkStep=propertyStepObject.get("CHECK_STEP");
        if(!checkStep.execute(map)){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        map.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IStep step1=propertyStepObject.get("MARK_STEP");
        step1.execute(map);
        // doing step
        map.put("propertyType",dto.getPropertyType());
        IStep step2=propertyStepObject.get("TYPE");
        step2.execute(map);
        // change step status to completed
        map.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(map);
        //planning for next step
        IStep step3=propertyStepObject.get("PLAN_NEXT_STEP");
        step3.execute(map);
        return "Property For Host with Id: "+ map.get("hostId") +" created with propertyId: "+ map.get("propertyId") ;
    }

    @Override
    @Transactional
    public String addPropertyBasicDetails(UUID hostId,UUID propertyId, AddPropertyBasicDetailsReqDTO dto) {
       HashMap<String,Object> map=new HashMap<>();
       map.put("hostId",hostId);
       map.put("propertyId",propertyId);
       map.put("propertyName",dto.getPropertyName());
       map.put("propertyDescription",dto.getPropertyDescription());
       map.put("licenceNum",dto.getLicenceNum());
       map.put("licenceExpiryDate",dto.getLicenceExpiryDate());
       map.put("checkInTime",dto.getCheckInTime());
       map.put("checkOutTime",dto.getCheckOutTime());
       // Check weather step exist or not
        map.put("currStepName",RegistrationStepEnums.BASIC_DETAILS);
        IStep checkStep=propertyStepObject.get("CHECK_STEP");
        if(!checkStep.execute(map)){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        map.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IStep step1=propertyStepObject.get("MARK_STEP");
        step1.execute(map);
        // doing step
        IStep step2=propertyStepObject.get("BASIC_DETAILS");
        step2.execute(map);
        // change step status to completed
        map.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(map);
        //planning for next step
        IStep step3=propertyStepObject.get("PLAN_NEXT_STEP");
        step3.execute(map);
        return "Details Added Successfully. Move to next Step";
    }

    @Override
    @Transactional
    public String addAddress(UUID hostId,UUID propertyId, AddAddressReqDTO dto) {
        HashMap<String,Object> map=new HashMap<>();
        map.put("hostId",hostId);
        map.put("propertyId",propertyId);
        map.put("address",dto.getAddress());
        map.put("landmark",dto.getLandmark());
        map.put("state",dto.getState());
        map.put("pinCode",dto.getPinCode());
        map.put("longitude",dto.getLongitude());
        map.put("latitude",dto.getLatitude());
        map.put("city",dto.getCity());
        // Check weather step exist or not
        map.put("currStepName",RegistrationStepEnums.ADDRESS);
        IStep checkStep=propertyStepObject.get("CHECK_STEP");
        if(!checkStep.execute(map)){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        map.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IStep step1=propertyStepObject.get("MARK_STEP");
        step1.execute(map);
        // doing step
        IStep step2=propertyStepObject.get("ADDRESS");
        step2.execute(map);
        // change step status to completed
        map.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(map);
        //planning for next step
        IStep step3=propertyStepObject.get("PLAN_NEXT_STEP");
        step3.execute(map);
        return "Address Added Successfully. Move to next Step";

    }

    @Override
    @Transactional
    public String addPropertyAmenities(UUID hostId ,UUID propertyId, AddAmenitiesReqDTO dto){
        HashMap<String,Object> map=new HashMap<>();
        map.put("hostId",hostId);
        map.put("propertyId",propertyId);
        map.put("amenityIds",dto.getAmenityIds());
        // Check weather step exist or not
        map.put("currStepName",RegistrationStepEnums.AMENITIES);
        IStep checkStep=propertyStepObject.get("CHECK_STEP");
        if(!checkStep.execute(map)){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        map.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IStep step1=propertyStepObject.get("MARK_STEP");
        step1.execute(map);
        // doing step
        IStep step2=propertyStepObject.get("ADD_AMENITY");
        step2.execute(map);
        // change step status to completed
        map.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(map);
        //planning for next step
        IStep step3=propertyStepObject.get("PLAN_NEXT_STEP");
        step3.execute(map);
        return "Amenities Added Successfully. Move to next Step";
    }

    @Override
    @Transactional
    public String addPropertyImages(UUID hostId,UUID propertyId, AddPropertyImagesReqDTO dto) {
        HashMap<String,Object> map=new HashMap<>();
        map.put("hostId",hostId);
        map.put("propertyId",propertyId);
        map.put("propertyImagesURL",dto.getPropertyImageReqDTOS());
        map.put("thumbnailImageURL",dto.getThumbnailImageURL());
        map.put("thumbnailImagePublicId",dto.getThumbnailImagePublicId());
        map.put("licenceImagePublicId",dto.getLicenceImagePublicId());
        map.put("licenceImageURL",dto.getLicenceImageURL());
        // Check weather step exist or not
        map.put("currStepName",RegistrationStepEnums.IMAGES);
        IStep checkStep=propertyStepObject.get("CHECK_STEP");
        if(!checkStep.execute(map)){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        map.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IStep step1=propertyStepObject.get("MARK_STEP");
        step1.execute(map);
        // doing step
        IStep step2=propertyStepObject.get("IMAGES");
        step2.execute(map);
        // change step status to completed
        map.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(map);
        return "Congratulations Property Added Successfully!! You can now add rooms to it. After rooms are successfully added we will start your Verification Process";
    }

}
