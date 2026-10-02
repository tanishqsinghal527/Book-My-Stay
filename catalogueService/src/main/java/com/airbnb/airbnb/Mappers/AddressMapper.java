package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.PropertyDTOS.AddAddressReqDTO;
import com.airbnb.airbnb.Entities.AddressEntity;
import org.springframework.stereotype.Service;

@Service
public class AddressMapper implements IAddressMapper{
    @Override
    public AddressEntity toAddressEntity(AddAddressReqDTO dto) {
        return AddressEntity.builder()
                .address(dto.getAddress())
                .landmark(dto.getLandmark())
                .state(dto.getState())
                .pinCode(dto.getPinCode())
                .longitude(dto.getLongitude())
                .latitude(dto.getLatitude())
                .city(dto.getCity())
                .build();
    }
}
