package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class AddRoomType implements IRoomSteps{

    private final RoomRepository roomRepository;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        RoomTypeEnums roomType=(RoomTypeEnums) context.get("roomType");
        UUID roomId=(UUID) context.get("roomId");
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()->new NotFoundException("Room with Id: "+roomId+" not found." ));
        UUID hostId=(UUID) context.get("hostId");
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to add new room to this property");
        }
        if(room.getRoomType()!=roomType && room.getProperty()!=null){
            RoomEntity existing=roomRepository.findByRoomTypeAndPropertyId(roomType, room.getProperty().getId()).orElse(null);
            if(existing!=null && !existing.getId().equals(room.getId())){
                throw new ConflictException("room with type: "+roomType+" already exist for propertyId: "+room.getProperty().getId());
            }
        }
        room.setRoomType(roomType);
        roomRepository.save(room);
        return "Room created with id: "+roomId;
    }
}
