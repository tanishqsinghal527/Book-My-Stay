package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.DTO.AvailabilityResDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Enums.ActiveStatusEnums;

import java.util.UUID;

public interface IAvailabilityService {

    public AvailabilityResDTO getAvailableDates(UUID roomId);

    public AvailabilityResDTO getUnavailableDates(UUID roomId);

    public String addRoomsForAvailability(RoomEventInterserviceDTO dto);

    public String changeAvailabilityStatus(RoomEventInterserviceDTO dto);

    public String deleteRoomFromAvailability(RoomEventInterserviceDTO dto);


    }
