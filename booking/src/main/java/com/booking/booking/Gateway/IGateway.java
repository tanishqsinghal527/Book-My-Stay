package com.booking.booking.Gateway;

import com.booking.booking.DTO.PropertyResDTO;

import java.util.UUID;

public interface IGateway {

    public PropertyResDTO getPropertyById(UUID propertyId);

}
