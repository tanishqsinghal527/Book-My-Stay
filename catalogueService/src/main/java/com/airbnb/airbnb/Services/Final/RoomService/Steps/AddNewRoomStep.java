package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class AddNewRoomStep implements IRoomSteps{

    private final RoomRepository roomRepository;
    private final PropertyRepository propertyRepository;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID propertyId=(UUID)(context.get("propertyId"));
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property with id: "+propertyId+" not found"));
        UUID hostId=(UUID) context.get("hostId");
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to add new room to this property");
        }
        RoomTypeEnums roomType=RoomTypeEnums.valueOf(context.get("roomType").toString());
        RoomEntity room=roomRepository.findByRoomTypeAndPropertyId(roomType,propertyId).orElse(null);
        if(room!=null){
            throw new ConflictException("room with type: "+roomType+" already exist for propertyId: "+propertyId);
        }
         room=RoomEntity.builder()
                .property(property)
                .build();
        room=roomRepository.save(room);
        context.put("roomId",room.getId());
        return "Room created successfully";
    }
}
