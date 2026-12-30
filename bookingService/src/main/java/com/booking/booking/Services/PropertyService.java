package com.booking.booking.Services;

import com.booking.booking.DTO.PropertyResDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.RoomPriceCalculationReqDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Gateway.IGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class PropertyService implements IPropertyService {

    private final IGateway gateway;

    @Override
    public HashMap<UUID, RoomResDTO> validateAndGetRequestedRooms(HashSet<UUID> requestedRoomIds, List<RoomResDTO> rooms){
        HashMap<UUID,RoomResDTO> requestedRooms=new HashMap<>();
        for(RoomResDTO roomDTO : rooms){
            if(requestedRoomIds.contains(roomDTO.getRoomId())){
                requestedRooms.put(roomDTO.getRoomId(),roomDTO);
            }
        }
        if(requestedRooms.isEmpty()){
            throw new NotFoundException("Rooms does not found");
        }
        List<UUID> missingRoomIds=new ArrayList<>();
        for(UUID roomId : requestedRoomIds){
            if(!requestedRooms.containsKey(roomId)){
                missingRoomIds.add(roomId);
            }
        }
        if(!missingRoomIds.isEmpty()){
            throw new NotFoundException("rooms with id: "+missingRoomIds+" not found");
        }
        List<UUID> unavailableRoomIds =new ArrayList<>();
        for(UUID roomId:requestedRooms.keySet()){
            RoomResDTO room=requestedRooms.get(roomId);
            if(room.getRoomVerificationStatus()!= VerificationStatusEnums.VERIFIED
                    || room.getActiveStatusEnums()!= ActiveStatusEnums.ACTIVE
                    || room.getPricePerNight() <= 0){
                unavailableRoomIds .add(room.getRoomId());
            }
        }
        if(!unavailableRoomIds .isEmpty()){
            throw new InvalidBookingException("Room with id: "+unavailableRoomIds +" not available for booking");
        }
        return requestedRooms;
    }

    @Override
    public PropertyResDTO findPropertyById(UUID propertyId){
        PropertyResDTO property=gateway.getPropertyById(propertyId);
        if(property==null){
            throw new NotFoundException("Property with id: "+propertyId+" not found");
        }
        // validating property if it is available for booking or not
        if(property.getPropertyStatus()!= ActiveStatusEnums.ACTIVE
                || property.getPropertyVerificationStatus()!= VerificationStatusEnums.VERIFIED){
            throw new InvalidBookingException("Property not available for booking");
        }
        // Validating room if it exists or not
        if(property.getRooms()==null || property.getRooms().isEmpty()){
            throw new NotFoundException("Property with id: "+propertyId+" doesn't have any active room for booking");
        }
        return property;
    }
}
