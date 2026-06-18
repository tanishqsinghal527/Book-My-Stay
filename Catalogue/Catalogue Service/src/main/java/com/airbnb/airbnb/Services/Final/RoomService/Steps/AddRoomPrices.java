package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Slf4j
public class AddRoomPrices implements IRoomSteps{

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
        log.info("room found");
        room.setPricePerNight((double)context.get("pricePerNight"));
        log.info("price set");
        room.setHourlyStayAvailable((Boolean) context.get("isHourlyStayAvailable"));
        log.info("hourly stay set");
        room.setPricePerHour((double)context.get("pricePerHour"));
        log.info("price per hour set");
        roomRepository.save(room);
        return "Congratulations, room added successfully!! We will soon start the verification step.";
    }
}
