package com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Events.PropertyCacheSyncEvent;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActiveStatusService implements IActiveStatusService {

    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final OutboxService outboxService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    @Override
    public String updatePropertyStatus(UUID hostId, UUID propertyId, ActiveStatusEnums status) {
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with id: " + propertyId + " not found."));
        if (!property.getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        if (status == ActiveStatusEnums.ACTIVE && property.getPropertyVerificationStatus() != VerificationStatusEnums.VERIFIED) {
            throw new InvalidException("Property is not verified so you can't activate your property");
        }
        List<BookingServiceKafkaEvent> activeRoomDeactivationEvents = new ArrayList<>();
        if (status != ActiveStatusEnums.ACTIVE && property.getRooms() != null) {
            for (RoomEntity room : property.getRooms()) {
                if (room.getActiveStatusEnums() == ActiveStatusEnums.ACTIVE) {
                    activeRoomDeactivationEvents.add(buildEvent(room, propertyId, ActiveStatusEnums.INACTIVE));
                }
            }
        }
        property.setPropertyStatus(status);
        propertyRepository.save(property);

        if (status != ActiveStatusEnums.ACTIVE && !activeRoomDeactivationEvents.isEmpty()) {
            roomRepository.updateRoomStatusToInactiveByPropertyId(propertyId);
            for (BookingServiceKafkaEvent event : activeRoomDeactivationEvents) {
                outboxService.enqueueBookingEvent(
                        AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC, event);
            }
        }

        eventPublisher.publishEvent(new PropertyCacheSyncEvent(propertyId, status != ActiveStatusEnums.ACTIVE, true));
        return "Property status changed to: " + status;
    }

    @Transactional
    @Override
    public String changeRoomActiveStatusByRoomId(UUID hostId, UUID roomId, ActiveStatusEnums status) {
        RoomEntity room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NotFoundException("room with id: " + roomId + " not found"));
        if (!room.getProperty().getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this room");
        }
        if (room.getActiveStatusEnums() == status) {
            return "room is already " + status;
        }
        if (status == ActiveStatusEnums.ACTIVE && room.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED) {
            throw new InvalidException("Room is not verified so you can't activate your room");
        }
        if (status == ActiveStatusEnums.ACTIVE && room.getProperty().getPropertyStatus() != ActiveStatusEnums.ACTIVE) {
            throw new InvalidException("Activate Property First");
        }
        room.setActiveStatusEnums(status);
        roomRepository.save(room);
        UUID propertyId = room.getProperty().getId();

        if (status == ActiveStatusEnums.ACTIVE) {
            outboxService.enqueueBookingEvent(
                    AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC,
                    buildEvent(room, propertyId, ActiveStatusEnums.ACTIVE));
        } else {
            outboxService.enqueueBookingEvent(
                    AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
                    buildEvent(room, propertyId, ActiveStatusEnums.INACTIVE));
        }
        eventPublisher.publishEvent(new PropertyCacheSyncEvent(propertyId, false, true));
        return "Updated successfully";
    }

    private BookingServiceKafkaEvent buildEvent(RoomEntity room, UUID propertyId, ActiveStatusEnums availabilityStatus) {
        return BookingServiceKafkaEvent.builder()
                .propertyId(propertyId)
                .roomId(room.getId())
                .roomType(room.getRoomType())
                .maxAdults(room.getMaxAdults())
                .maxChildren(room.getMaxChildren())
                .maxInfants(room.getMaxInfants())
                .noOfBedrooms(room.getNoOfBedrooms())
                .noOfBathrooms(room.getNoOfBathrooms())
                .roomDescription(room.getRoomDescription())
                .noOfRooms(room.getNoOfRooms())
                .pricePerNight(room.getPricePerNight())
                .roomThumbnailImageURL(room.getRoomThumbnailImageURL())
                .roomActiveStatus(availabilityStatus)
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .build();
    }
}
