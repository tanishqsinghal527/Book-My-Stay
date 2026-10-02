package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.DTO.HostDTO.HostRoomDetailedDashboardResDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedRoomDTO;

import java.util.UUID;

public interface IRoomReadService {

    public UserDetailedRoomDTO getRoomDetailsByIdUserDTO(UUID roomId);

    public HostRoomDetailedDashboardResDTO getRoomDetailsByIdHostDTO(UUID hostId,UUID roomId);
    }
