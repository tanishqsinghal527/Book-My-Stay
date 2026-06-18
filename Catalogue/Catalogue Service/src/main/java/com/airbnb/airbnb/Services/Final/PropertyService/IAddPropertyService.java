package com.airbnb.airbnb.Services.Final.PropertyService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyBasicDetailsReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyImagesReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.AddPropertyTypeReqDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.ResDTO.AddPropertyResDTO;

import java.util.HashMap;
import java.util.UUID;

public interface IAddPropertyService {

    public AddPropertyResDTO addNewProperty(UUID hostId, AddPropertyTypeReqDTO dto);

    public String addPropertyBasicDetails(UUID hostId,UUID propertyId, AddPropertyBasicDetailsReqDTO dto);

    public String addAddress(UUID hostId,UUID propertyId, AddAddressReqDTO dto);

    public String addPropertyAmenities(UUID hostId ,UUID propertyId, AddAmenitiesReqDTO dto);

    public String addPropertyImages(UUID hostId,UUID propertyId, AddPropertyImagesReqDTO dto);
}
