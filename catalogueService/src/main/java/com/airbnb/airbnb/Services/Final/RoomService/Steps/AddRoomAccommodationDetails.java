package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class AddRoomAccommodationDetails implements IRoomSteps{

    private final RoomRepository roomRepository;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID roomId=(UUID)context.get("roomId");
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()->new NotFoundException("Room with Id: "+roomId+" not found." ));
        UUID hostId=(UUID) context.get("hostId");
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to add new room to this property");
        }
        room.setMaxAdults((int)context.get("maxAdults"));
        room.setMaxChildren((int)context.get("maxChildren"));
        room.setMaxInfants((int)context.get("maxInfants"));
        roomRepository.save(room);
        return "Accommodation details Added Successfully. Move to next Step";
    }
}
