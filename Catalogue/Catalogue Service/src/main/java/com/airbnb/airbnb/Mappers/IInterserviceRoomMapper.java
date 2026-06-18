package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterservicePropertyDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterserviceRoomDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;

import java.util.HashMap;
import java.util.UUID;

public interface IInterserviceRoomMapper {

    public InterservicePropertyDTO toInterservicePropertyDTO(PropertyEntity property, HashMap<UUID, RegistrationStatusEnums> map);

    public InterserviceRoomDTO toInterserviceRoomDTO(RoomEntity room);
    }
