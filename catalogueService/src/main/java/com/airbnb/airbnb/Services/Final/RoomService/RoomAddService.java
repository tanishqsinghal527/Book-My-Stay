package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.*;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RoomStepsEnums;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import com.airbnb.airbnb.Services.Final.RoomService.Steps.IRoomSteps;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Slf4j
public class RoomAddService implements IRoomAddService {

    private final HashMap<RoomStepsEnums, IRoomSteps> roomStepObj;
    private final IRegistrationStepStatusService registrationStepStatusService;

    @Transactional
    @Override
    public AddRoomResDTO addNewRoom(UUID hostId,UUID propertyId, AddRoomTypeReqDTO dto){
        RegistrationStatusEnums registrationStatusEnums=registrationStepStatusService.getRegistrationStatusEnums(propertyId);
        if(registrationStatusEnums!=RegistrationStatusEnums.COMPLETED){
            throw new InvalidException("Complete property Registration first");
        }
        log.info("req came to add new room");
        HashMap<String,Object> context=new HashMap<>();
        context.put("propertyId",propertyId);
        context.put("hostId",hostId);
        context.put("roomType",dto.getRoomType());
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.ADD_NEW_ROOM);
        step1.execute(context);
        log.info("add new room step executed");
        context.put("currStepName", RegistrationStepEnums.ADD_NEW_ROOM);
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.PLAN_NEXT_ROOM_STEP);
       step2.execute(context);
        log.info("plan next step executed");
        return addRoomType(context,dto);
    }

    @Transactional
    private AddRoomResDTO addRoomType(HashMap<String,Object> context, AddRoomTypeReqDTO dto) {
        // Check weather step exist or not
        log.info("adding type");
        UUID propertyId=(UUID) context.get("propertyId");
        UUID hostId=(UUID) context.get("hostId");
        UUID roomId=(UUID) context.get("roomId");
        context.put("currStepName",RegistrationStepEnums.TYPE);
        IRoomSteps checkStep=roomStepObj.get(RoomStepsEnums.CHECK_STEP);
        if(checkStep.execute(context).equals("false")){
            return AddRoomResDTO.builder()
                    .propertyId(propertyId)
                    .hostId(hostId)
                    .roomId(roomId)
                    .message("Step already completed...")
                    .build();
        }
        log.info("step status checked");
        // change step status from not started to in progress
        context.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.MARK_ROOM_STEP);
        step1.execute(context);
        // doing step
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_TYPE);
        step2.execute(context);
        // change step status to completed
        context.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(context);
        //planning for next step
        IRoomSteps step3=roomStepObj.get(RoomStepsEnums.PLAN_NEXT_ROOM_STEP);
        step3.execute(context);
        return AddRoomResDTO.builder()
                .propertyId(propertyId)
                .hostId(hostId)
                .roomId(roomId)
                .message("room created successfully")
                .build();
    }

    @Transactional
    @Override
    public String addRoomBasicDetails(UUID hostId,UUID propertyId, UUID roomId, AddRoomBasicDetailsReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("propertyId",propertyId);
        context.put("roomId",roomId);
        context.put("currStepName",RegistrationStepEnums.BASIC_DETAILS);
        context.put("hostId",hostId);
        IRoomSteps checkStep=roomStepObj.get(RoomStepsEnums.CHECK_STEP);
        if(checkStep.execute(context).equals("false")){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        context.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.MARK_ROOM_STEP);
        step1.execute(context);
        // doing step
        context.put("roomDescription",dto.getRoomDescription());
        context.put("noOfRooms",dto.getNoOfRooms());
        context.put("noOfBedrooms",dto.getNoOfBedrooms());
        context.put("noOfBathrooms",dto.getNoOfBathrooms());
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_BASIC_DETAILS);
        step2.execute(context);
        // change step status to completed
        context.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(context);
        //planning for next step
        IRoomSteps step3=roomStepObj.get(RoomStepsEnums.PLAN_NEXT_ROOM_STEP);
        step3.execute(context);
        return "Room Basic details added";
    }

    @Transactional
    @Override
    public String addRoomAccommodationDetails(UUID hostId,UUID propertyId, UUID roomId, AddRoomAccommodationDetailsReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("propertyId",propertyId);
        context.put("roomId",roomId);
        context.put("currStepName",RegistrationStepEnums.ACCOMMODATION_DETAILS);
        context.put("hostId",hostId);
        IRoomSteps checkStep=roomStepObj.get(RoomStepsEnums.CHECK_STEP);
        if(checkStep.execute(context).equals("false")){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        context.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.MARK_ROOM_STEP);
        step1.execute(context);
        // doing step
        context.put("maxAdults",dto.getMaxAdults());
        context.put("maxChildren",dto.getMaxChildren());
        context.put("maxInfants",dto.getMaxInfants());
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_ACCOMMODATION);
        step2.execute(context);
        // change step status to completed
        context.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(context);
        //planning for next step
        IRoomSteps step3=roomStepObj.get(RoomStepsEnums.PLAN_NEXT_ROOM_STEP);
        step3.execute(context);
        return "";
    }

    @Transactional
    @Override
    public String addRoomAmenities(UUID hostId,UUID propertyId, UUID roomId, AddAmenitiesReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("propertyId",propertyId);
        context.put("roomId",roomId);
        context.put("currStepName",RegistrationStepEnums.AMENITIES);
        context.put("hostId",hostId);
        IRoomSteps checkStep=roomStepObj.get(RoomStepsEnums.CHECK_STEP);
        if(checkStep.execute(context).equals("false")){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        context.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.MARK_ROOM_STEP);
        step1.execute(context);
        // doing step
        context.put("amenityIds",dto.getAmenityIds());
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_AMENITIES);
        step2.execute(context);
        // change step status to completed
        context.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(context);
        //planning for next step
        IRoomSteps step3=roomStepObj.get(RoomStepsEnums.PLAN_NEXT_ROOM_STEP);
        step3.execute(context);
        return "";
    }

    @Transactional
    @Override
    public String addRoomImages(UUID hostId,UUID propertyId, UUID roomId, AddRoomImagesReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("propertyId",propertyId);
        context.put("roomId",roomId);
        context.put("currStepName",RegistrationStepEnums.IMAGES);
        context.put("hostId",hostId);
        IRoomSteps checkStep=roomStepObj.get(RoomStepsEnums.CHECK_STEP);
        if(checkStep.execute(context).equals("false")){
            return "Step Already Completed...";
        }
        // change step status from not started to in progress
        context.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.MARK_ROOM_STEP);
        step1.execute(context);
        // doing step
        context.put("roomImagesURL",dto.getRoomImagesURL());
        context.put("roomThumbnailImageURL",dto.getRoomThumbnailImageURL());
        context.put("roomThumbnailImagePublicId",dto.getRoomThumbnailImagePublicId());
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_IMAGES);
        step2.execute(context);
        // change step status to completed
        context.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(context);
        //planning for next step
        IRoomSteps step3=roomStepObj.get(RoomStepsEnums.PLAN_NEXT_ROOM_STEP);
        step3.execute(context);
        return "";
    }

    @Transactional
    @Override
    public String addRoomPrices(UUID hostId,UUID propertyId, UUID roomId, AddRoomPriceReqDTO dto) {
        // Check weather step exist or not
        HashMap<String,Object> context=new HashMap<>();
        context.put("propertyId",propertyId);
        context.put("roomId",roomId);
        context.put("currStepName",RegistrationStepEnums.PRICE);
        context.put("hostId",hostId);
        IRoomSteps checkStep=roomStepObj.get(RoomStepsEnums.CHECK_STEP);
        if(checkStep.execute(context).equals("false")){
            return "Step Already Completed...";
        }
        log.info("check step executed");
        // change step status from not started to in progress
        context.put("stepStatus", RegistrationStepStatusEnums.IN_PROGRESS);
        IRoomSteps step1=roomStepObj.get(RoomStepsEnums.MARK_ROOM_STEP);
        step1.execute(context);
        log.info("status marked successfully");
        // doing step
        context.put("pricePerNight",dto.getPricePerNight());
        log.info("{}",dto.getHourlyStayAvailable());
        context.put("isHourlyStayAvailable",dto.getHourlyStayAvailable());
        context.put("pricePerHour",dto.getPricePerHour());
        IRoomSteps step2=roomStepObj.get(RoomStepsEnums.ADD_ROOM_PRICES);
        step2.execute(context);
        log.info("saved successfully");
        // change step status to completed
        context.put("stepStatus",RegistrationStepStatusEnums.COMPLETED);
        step1.execute(context);
        return "Congratulations, room added successfully!! We will soon start the verification step.";
    }
}
