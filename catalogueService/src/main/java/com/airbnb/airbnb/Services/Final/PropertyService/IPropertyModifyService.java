package com.airbnb.airbnb.Services.Final.PropertyService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyBasicDetailsReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyImagesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyTypeReqDTO;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;

import java.util.UUID;

public interface IPropertyModifyService {

    public String modifyPropertyType(UUID hostId,UUID propertyId, AddPropertyTypeReqDTO dto);

    public String modifyPropertyBasicDetails(UUID hostId,UUID propertyId, AddPropertyBasicDetailsReqDTO dto);

    public String modifyPropertyAddress(UUID hostId,UUID propertyId, AddAddressReqDTO dto);

    public String modifyPropertyAmenities(UUID hostId,UUID propertyId, AddAmenitiesReqDTO dto);

    public String modifyPropertyImages(UUID hostId,UUID propertyId, AddPropertyImagesReqDTO dto);

    public String cancelPropertyRegistration(UUID hostId,UUID registrationId);

    public String deletePropertyById(UUID hostId,UUID propertyId);

}