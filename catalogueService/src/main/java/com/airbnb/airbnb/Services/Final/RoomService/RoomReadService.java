package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.DTO.HostDTO.HostRoomDetailedDashboardResDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisDetailedRoomDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedRoomDTO;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Mappers.HostMapper;
import com.airbnb.airbnb.Mappers.RedisMapper;
import com.airbnb.airbnb.Mappers.UserMapper;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@RequiredArgsConstructor
@Service
public class RoomReadService implements IRoomReadService{

    private final RoomRepository roomRepository;
    private final UserMapper userMapper;
    private final HostMapper hostMapper;

    private RoomEntity getRoomById(UUID roomId){
        return roomRepository.findById(roomId)
                .orElseThrow(()->new NotFoundException("Room with Id: "+roomId+" not found" ));
    }

    @Override
    public UserDetailedRoomDTO getRoomDetailsByIdUserDTO(UUID roomId) {
        RoomEntity room = getRoomById(roomId);
        if (room.getProperty() == null
                || room.getProperty().getPropertyVerificationStatus() != VerificationStatusEnums.VERIFIED
                || room.getProperty().getPropertyStatus() != ActiveStatusEnums.ACTIVE
                || room.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED
                || room.getActiveStatusEnums() != ActiveStatusEnums.ACTIVE
                || room.getPricePerNight() <= 0) {
            throw new InvalidException("room with id: " + roomId + " is currently not available for booking");
        }
        return userMapper.toUserDetailedRoomDTO(room);
    }

    @Override
    public HostRoomDetailedDashboardResDTO getRoomDetailsByIdHostDTO(UUID hostId,UUID roomId) {
        RoomEntity room=getRoomById(roomId);
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not allowed to access this room");
        }
        return hostMapper.hostRoomDetailedDashboardDTO(room);
    }
}
