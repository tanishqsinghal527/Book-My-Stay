package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.AmenityEntity;
import com.airbnb.airbnb.Entities.RoomAmenitiesEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.AmenityRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Util.PropertyUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class AddRoomAmenities implements IRoomSteps{

    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final PropertyUtil propertyUtil;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID roomId=(UUID)context.get("roomId");
        List<UUID> amenityIds=(List<UUID>) context.get("amenityIds");
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()->new NotFoundException("Room with Id: "+roomId+" not found." ));
        UUID hostId=(UUID) context.get("hostId");
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to add new room to this property");
        }
        List<AmenityEntity> amenities =amenityRepository.findAllById(amenityIds);
        propertyUtil.checkAmenity(amenities, amenityIds.size(), AmenityTypeEnums.ROOM_AMENITY);
        List<RoomAmenitiesEntity> roomAmenitiesEntities=new ArrayList<>();
        for(AmenityEntity amenity:amenities){
            roomAmenitiesEntities.add(
                    RoomAmenitiesEntity.builder()
                            .amenity(amenity)
                            .room(room)
                            .build()
            );
        }
        if(room.getRoomAmenities()==null){
            room.setRoomAmenities(new ArrayList<>());
        }
        room.getRoomAmenities().clear();
        room.getRoomAmenities().addAll(roomAmenitiesEntities);
        return "Amenities Added Successfully. Move to next Step";
    }
}
