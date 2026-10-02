package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RoomStepsEnums;
import com.airbnb.airbnb.Services.Final.RoomService.Steps.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;

@Configuration
public class RoomConfig {

    @Bean
    public HashMap<RegistrationStepEnums, RegistrationStepEnums> nextRoomStep(){
        HashMap<RegistrationStepEnums,RegistrationStepEnums> map=new HashMap<>();
        map.put(RegistrationStepEnums.ADD_NEW_ROOM,RegistrationStepEnums.TYPE);
        map.put(RegistrationStepEnums.TYPE,RegistrationStepEnums.BASIC_DETAILS);
        map.put(RegistrationStepEnums.BASIC_DETAILS,RegistrationStepEnums.ACCOMMODATION_DETAILS);
        map.put(RegistrationStepEnums.ACCOMMODATION_DETAILS,RegistrationStepEnums.AMENITIES);
        map.put(RegistrationStepEnums.AMENITIES,RegistrationStepEnums.IMAGES);
        map.put(RegistrationStepEnums.IMAGES,RegistrationStepEnums.PRICE);
        return map;
    }
    @Bean
    public HashMap<RoomStepsEnums, IRoomSteps> roomStepObj(AddNewRoomStep addNewRoomStep,
                                                           AddRoomType addRoomType,
                                                           AddRoomBasicDetails addRoomBasicDetails,
                                                           AddRoomAccommodationDetails addRoomAccommodationDetails,
                                                           AddRoomAmenities addRoomAmenities,
                                                           AddRoomImages addRoomImages,
                                                           AddRoomPrices addRoomPrices,
                                                           CancelRoomRegistration cancelRoomRegistration,
                                                           DeleteRoom deleteRoom,
                                                           MarkRoomStep markRoomStep,
                                                           PlanNextRoomStep planNextRoomStep,
                                                           CheckStep checkStep){
        HashMap<RoomStepsEnums,IRoomSteps> map=new HashMap<>();
        map.put(RoomStepsEnums.ADD_NEW_ROOM,addNewRoomStep);
        map.put(RoomStepsEnums.ADD_ROOM_TYPE,addRoomType);
        map.put(RoomStepsEnums.ADD_ROOM_BASIC_DETAILS,addRoomBasicDetails);
        map.put(RoomStepsEnums.ADD_ROOM_ACCOMMODATION,addRoomAccommodationDetails);
        map.put(RoomStepsEnums.ADD_ROOM_AMENITIES,addRoomAmenities);
        map.put(RoomStepsEnums.ADD_ROOM_IMAGES,addRoomImages);
        map.put(RoomStepsEnums.ADD_ROOM_PRICES,addRoomPrices);
        map.put(RoomStepsEnums.CANCEL_ROOM_REGISTRATION,cancelRoomRegistration);
        map.put(RoomStepsEnums.DELETE_ROOM,deleteRoom);
        map.put(RoomStepsEnums.MARK_ROOM_STEP,markRoomStep);
        map.put(RoomStepsEnums.PLAN_NEXT_ROOM_STEP,planNextRoomStep);
        map.put(RoomStepsEnums.CHECK_STEP,checkStep);
        return map;
    }
}
