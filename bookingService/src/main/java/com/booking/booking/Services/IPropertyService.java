package com.booking.booking.Services;

import com.booking.booking.DTO.PropertyResDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.RoomPriceCalculationReqDTO;
import com.booking.booking.DTO.RoomResDTO;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public interface IPropertyService {

    public  HashMap<UUID, RoomResDTO> validateAndGetRequestedRooms(HashSet<UUID> requestedRoomIds, List<RoomResDTO> rooms);

    public PropertyResDTO findPropertyById(UUID propertyId);
}
