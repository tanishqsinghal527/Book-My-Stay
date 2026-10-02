package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.*;

import java.util.UUID;

public interface IRoomAddService {
    public AddRoomResDTO addNewRoom(UUID hostId,UUID propertyId, AddRoomTypeReqDTO dto);

    public String addRoomBasicDetails(UUID hostId,UUID propertyId, UUID roomId, AddRoomBasicDetailsReqDTO dto);

    public String addRoomAccommodationDetails(UUID hostId,UUID propertyId, UUID roomId, AddRoomAccommodationDetailsReqDTO dto);

    public String addRoomAmenities(UUID hostId,UUID propertyId, UUID roomId, AddAmenitiesReqDTO dto);

    public String addRoomImages(UUID hostId,UUID propertyId, UUID roomId, AddRoomImagesReqDTO dto);

    public String addRoomPrices(UUID hostId,UUID propertyId, UUID roomId, AddRoomPriceReqDTO dto);
}
