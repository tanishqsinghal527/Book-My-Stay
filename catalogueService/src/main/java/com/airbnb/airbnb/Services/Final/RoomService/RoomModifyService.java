package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.DTO.RoomDTOS.*;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomStepsEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Events.PropertyCacheSyncEvent;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.RoomService.Steps.IRoomSteps;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;

    private void publishCacheSync(UUID roomId, boolean refreshFeed) {
        RoomEntity room = roomRepository.findById(roomId).orElse(null);
        if (room != null && room.getProperty() != null) {
            eventPublisher.publishEvent(new PropertyCacheSyncEvent(room.getProperty().getId(), false, refreshFeed));
        }
    }

    @Transactional
    @Override
    public String modifyRoomType(UUID hostId, UUID roomId, AddRoomTypeReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("hostId", hostId);
        context.put("roomType", dto.getRoomType());
        IRoomSteps step2 = roomStepObj.get(RoomStepsEnums.ADD_ROOM_TYPE);
        step2.execute(context);
        publishCacheSync(roomId, false);
        return "Room type modified successfully";
    }

    @Transactional
    @Override
    public String modifyRoomBasicDetails(UUID hostId, UUID roomId, AddRoomBasicDetailsReqDTO dto) {
        RoomEntity before = roomRepository.findById(roomId).orElse(null);
        Integer oldStock = before != null ? before.getNoOfRooms() : null;

        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("roomDescription", dto.getRoomDescription());
        context.put("noOfRooms", dto.getNoOfRooms());
        context.put("noOfBedrooms", dto.getNoOfBedrooms());
        context.put("noOfBathrooms", dto.getNoOfBathrooms());
        context.put("hostId", hostId);
        IRoomSteps step2 = roomStepObj.get(RoomStepsEnums.ADD_ROOM_BASIC_DETAILS);
        step2.execute(context);

        RoomEntity updated = roomRepository.findById(roomId).orElse(null);
        if (updated != null && updated.getProperty() != null
                && oldStock != null && oldStock != updated.getNoOfRooms()
                && updated.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED
                && updated.getActiveStatusEnums() == ActiveStatusEnums.ACTIVE) {
            BookingServiceKafkaEvent stockEvent = BookingServiceKafkaEvent.builder()
                    .propertyId(updated.getProperty().getId())
                    .roomId(updated.getId())
                    .roomType(updated.getRoomType())
                    .maxAdults(updated.getMaxAdults())
                    .maxChildren(updated.getMaxChildren())
                    .maxInfants(updated.getMaxInfants())
                    .noOfBedrooms(updated.getNoOfBedrooms())
                    .noOfBathrooms(updated.getNoOfBathrooms())
                    .roomDescription(updated.getRoomDescription())
                    .noOfRooms(updated.getNoOfRooms())
                    .pricePerNight(updated.getPricePerNight())
                    .roomThumbnailImageURL(updated.getRoomThumbnailImageURL())
                    .roomActiveStatus(updated.getActiveStatusEnums())
                    .roomVerificationStatus(updated.getRoomVerificationStatus())
                    .build();
            outboxService.enqueueBookingEvent(
                    AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
                    stockEvent);
        }

        publishCacheSync(roomId, false);
        return "Room details modified";
    }

    @Transactional
    @Override
    public String modifyRoomAccommodationDetails(UUID hostId, UUID roomId, AddRoomAccommodationDetailsReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("maxAdults", dto.getMaxAdults());
        context.put("maxChildren", dto.getMaxChildren());
        context.put("maxInfants", dto.getMaxInfants());
        context.put("hostId", hostId);
        IRoomSteps step2 = roomStepObj.get(RoomStepsEnums.ADD_ROOM_ACCOMMODATION);
        step2.execute(context);
        publishCacheSync(roomId, false);
        return "accommodation details modified";
    }

    @Transactional
    @Override
    public String modifyRoomAmenities(UUID hostId, UUID roomId, AddAmenitiesReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("amenityIds", dto.getAmenityIds());
        context.put("hostId", hostId);
        IRoomSteps step2 = roomStepObj.get(RoomStepsEnums.ADD_ROOM_AMENITIES);
        step2.execute(context);
        publishCacheSync(roomId, false);
        return "amenities modified";
    }

    @Transactional
    @Override
    public String modifyRoomImages(UUID hostId, UUID roomId, AddRoomImagesReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("roomImagesURL", dto.getRoomImagesURL());
        context.put("roomThumbnailImageURL", dto.getRoomThumbnailImageURL());
        context.put("roomThumbnailImagePublicId", dto.getRoomThumbnailImagePublicId());
        context.put("hostId", hostId);
        IRoomSteps step2 = roomStepObj.get(RoomStepsEnums.ADD_ROOM_IMAGES);
        step2.execute(context);
        verificationStatus.changeRoomVerificationStatus(roomId, VerificationStatusEnums.PENDING);
        return "images modified. It also lead to loss of verification status and your room becomes inactive. To activate again schedule a verification";
    }

    @Transactional
    @Override
    public String modifyRoomPrices(UUID hostId, UUID roomId, AddRoomPriceReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("pricePerNight", dto.getPricePerNight());
        context.put("hostId", hostId);
        IRoomSteps step2 = roomStepObj.get(RoomStepsEnums.ADD_ROOM_PRICES);
        step2.execute(context);
        publishCacheSync(roomId, true);
        return "prices modified";
    }

    @Transactional
    @Override
    public String cancelRoomRegistration(UUID hostId, UUID registrationId) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("registrationId", registrationId);
        map.put("hostId", hostId);
        IRoomSteps cancelRegistrationObj = roomStepObj.get(RoomStepsEnums.CANCEL_ROOM_REGISTRATION);
        return cancelRegistrationObj.execute(map);
    }

    @Transactional
    @Override
    public String deleteRoomById(UUID hostId, UUID roomId) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("hostId", hostId);
        IRoomSteps step = roomStepObj.get(RoomStepsEnums.DELETE_ROOM);
        step.execute(context);
        return "Room deleted successfully";
    }
}
