package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.Entities.AddressEntity;

public interface IAddressMapper {
    public AddressEntity toAddressEntity(AddAddressReqDTO dto);
}
