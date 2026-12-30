package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.*;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RoomStepsEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.IElasticSearchService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
import com.airbnb.airbnb.Services.Final.RoomService.Steps.IRoomSteps;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomModifyService implements IRoomModifyService {

    private final HashMap<RoomStepsEnums, IRoomSteps> roomStepObj;
    private final IVerificationService verificationStatus;
    private final RoomRepository roomRepository;
    private final IRedisService redisService;
    private final IElasticSearchService elasticSearchService;

    private void refreshPropertyCaches(UUID roomId){
        RoomEntity room=roomRepository.findById(roomId).orElse(null);
        if(room!=null && room.getProperty()!=null){
            UUID propertyId=room.getProperty().getId();
            redisService.deletePropertyById(propertyId);
            elasticSearchService.deletePropertyById(propertyId);
            elasticSearchService.addPropertyById(propertyId);
        }
    }

    @Transactional
    @Override
    public String modifyRoomType(UUID hostId,UUID roomId ,AddRoomTypeReqDTO dto) {
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("hostId",hostId);
        context.put("roomType",dto.getRoomType());
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_TYPE);
        step2.execute(context);
        refreshPropertyCaches(roomId);
        return "Room type modified successfully";
    }

    @Transactional
    @Override
    public String modifyRoomBasicDetails(UUID hostId,UUID roomId, AddRoomBasicDetailsReqDTO dto) {
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("roomDescription",dto.getRoomDescription());
        context.put("noOfRooms",dto.getNoOfRooms());
        context.put("noOfBedrooms",dto.getNoOfBedrooms());
        context.put("noOfBathrooms",dto.getNoOfBathrooms());
        context.put("hostId",hostId);
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_BASIC_DETAILS);
        step2.execute(context);
        refreshPropertyCaches(roomId);
        return "Room details modified";
    }

    @Transactional
    @Override
    public String modifyRoomAccommodationDetails(UUID hostId,UUID roomId, AddRoomAccommodationDetailsReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("maxAdults",dto.getMaxAdults());
        context.put("maxChildren",dto.getMaxChildren());
        context.put("maxInfants",dto.getMaxInfants());
        context.put("hostId",hostId);
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_ACCOMMODATION);
        step2.execute(context);
        refreshPropertyCaches(roomId);
        return "accommodation details modified";
    }

    @Transactional
    @Override
    public String modifyRoomAmenities(UUID hostId, UUID roomId, AddAmenitiesReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("amenityIds",dto.getAmenityIds());
        context.put("hostId",hostId);
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_AMENITIES);
        step2.execute(context);
        refreshPropertyCaches(roomId);
        return "amenities modified";
    }

    // modifying room images can lead to re-verification and loss of verification status
    @Transactional
    @Override
    public String modifyRoomImages(UUID hostId,UUID roomId, AddRoomImagesReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("roomImagesURL",dto.getRoomImagesURL());
        context.put("roomThumbnailImageURL",dto.getRoomThumbnailImageURL());
        context.put("roomThumbnailImagePublicId",dto.getRoomThumbnailImagePublicId());
        context.put("hostId",hostId);
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_IMAGES);
        step2.execute(context);
        verificationStatus.changeRoomVerificationStatus(roomId,VerificationStatusEnums.PENDING);
        return "images modified. It also lead to loss of verification status and your room becomes inactive. To activate again schedule a verification";
    }

    @Transactional
    @Override
    public String modifyRoomPrices(UUID hostId,UUID roomId, AddRoomPriceReqDTO dto) {
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("pricePerNight",dto.getPricePerNight());
        context.put("hostId",hostId);
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_PRICES);
        step2.execute(context);
        refreshPropertyCaches(roomId);
        return "prices modified";
    }

    @Transactional
    @Override
    public String cancelRoomRegistration(UUID hostId,UUID registrationId){
        HashMap<String,Object> map=new HashMap<>();
        map.put("registrationId",registrationId);
        map.put("hostId",hostId);
        IRoomSteps cancelRegistrationObj=roomStepObj.get(RoomStepsEnums.CANCEL_ROOM_REGISTRATION);
        String isCancelled=cancelRegistrationObj.execute(map);
        if(isCancelled.equals("false")){
            return "Registration already completed. So can't cancel it.";
        }
        if(isCancelled.equals("already cancelled")){
            return "Registration already cancelled.";
        }
        return "Registration Cancelled Successfully";
    }

    @Transactional
    @Override
    public String deleteRoomById(UUID hostId,UUID roomId){
        HashMap<String,Object> context=new HashMap<>();
        context.put("roomId",roomId);
        context.put("hostId",hostId);
        // this step deletes room from redis and elastic search both
        IRoomSteps step=roomStepObj.get(RoomStepsEnums.DELETE_ROOM);
        step.execute(context);
        return "Room deleted successfully";
    }



}
