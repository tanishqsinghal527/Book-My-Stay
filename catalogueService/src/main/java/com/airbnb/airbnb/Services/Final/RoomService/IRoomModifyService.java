package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.*;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;

import java.util.UUID;

public interface IRoomModifyService {
    public String modifyRoomType(UUID hostId,UUID roomId, AddRoomTypeReqDTO dto);

    public String modifyRoomBasicDetails(UUID hostId, UUID roomId, AddRoomBasicDetailsReqDTO dto);

    public String modifyRoomAccommodationDetails(UUID hostId, UUID roomId, AddRoomAccommodationDetailsReqDTO dto);

    public String modifyRoomAmenities(UUID hostId,UUID roomId, AddAmenitiesReqDTO dto);

    public String modifyRoomImages(UUID hostId,UUID roomId, AddRoomImagesReqDTO dto);

    public String modifyRoomPrices(UUID hostId,UUID roomId, AddRoomPriceReqDTO dto);

    public String cancelRoomRegistration(UUID hostId,UUID registrationId);

    public String deleteRoomById(UUID hostId,UUID roomId);

    }
