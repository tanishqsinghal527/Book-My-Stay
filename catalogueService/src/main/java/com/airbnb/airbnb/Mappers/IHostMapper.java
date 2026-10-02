package com.airbnb.airbnb.Mappers;


import com.airbnb.airbnb.DTO.HostDTO.HostPropertyDashboardResDTO;
import com.airbnb.airbnb.DTO.HostDTO.HostPropertyDetailedDashboardResDTO;
import com.airbnb.airbnb.DTO.HostDTO.HostRoomDetailedDashboardResDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;

import java.util.HashMap;
import java.util.UUID;

public interface IHostMapper {

    public HostPropertyDashboardResDTO toHostPropertyDashboardResDTO(PropertyEntity property, RegistrationStatusEnums propertyRegistrationStatus);

    public HostPropertyDetailedDashboardResDTO toHostPropertyDetailedDashboardResDTO(PropertyEntity property, HashMap<UUID,RegistrationStatusEnums> roomRegistrationStatus);

    public HostRoomDetailedDashboardResDTO hostRoomDetailedDashboardDTO(RoomEntity room);
}
