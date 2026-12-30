package com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    @Transactional
    @Override
    public String updatePropertyStatus(UUID hostId, UUID propertyId, ActiveStatusEnums status) {
        // Always lock parent Property first to prevent race with room activation (C08)
        PropertyEntity property = propertyRepository.findByIdForUpdate(propertyId)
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
                    long nextVersion = room.nextRoomVersion();
                    roomRepository.save(room);
                    activeRoomDeactivationEvents.add(buildEvent(room, propertyId, ActiveStatusEnums.INACTIVE, nextVersion));
                }
            }
        }
        property.setPropertyStatus(status);
        property.bumpVersion();
        propertyRepository.save(property);

        if (status != ActiveStatusEnums.ACTIVE && !activeRoomDeactivationEvents.isEmpty()) {
            roomRepository.updateRoomStatusToInactiveByPropertyId(propertyId);
            for (BookingServiceKafkaEvent event : activeRoomDeactivationEvents) {
                outboxService.enqueueBookingEvent(
                        AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC, event);
            }
        }

        // Persist durable cache + search sync inside the business transaction (C05)
        outboxService.enqueueDurableCacheAndSearchSync(propertyId, true, property.getDataVersion());
        return "Property status changed to: " + status;
    }

    @Transactional
    @Override
    public String changeRoomActiveStatusByRoomId(UUID hostId, UUID roomId, ActiveStatusEnums status) {
        // Project only parent ID first so we never load a stale eager parent before locking it (C08)
        UUID propertyId = roomRepository.findPropertyIdByRoomId(roomId)
                .orElseThrow(() -> new NotFoundException("room with id: " + roomId + " not found"));
        // Lock parent Property first to match updatePropertyStatus lock order (C08)
        PropertyEntity property = propertyRepository.findByIdForUpdate(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with id: " + propertyId + " not found"));
        if (!property.getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this room");
        }
        // Load fresh locked room after parent lock (C01, C08)
        RoomEntity room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new NotFoundException("room with id: " + roomId + " not found"));
        if (room.getActiveStatusEnums() == status) {
            return "room is already " + status;
        }
        if (status == ActiveStatusEnums.ACTIVE && room.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED) {
            throw new InvalidException("Room is not verified so you can't activate your room");
        }
        if (status == ActiveStatusEnums.ACTIVE && property.getPropertyStatus() != ActiveStatusEnums.ACTIVE) {
            throw new InvalidException("Activate Property First");
        }
        room.setActiveStatusEnums(status);
        long nextVersion = room.nextRoomVersion();
        roomRepository.save(room);
        property.bumpVersion();
        propertyRepository.save(property);

        if (status == ActiveStatusEnums.ACTIVE) {
            outboxService.enqueueBookingEvent(
                    AddPropertyKafkaConfig.ADD_ROOM_FROM_AVAILABILITY_TOPIC,
                    buildEvent(room, propertyId, ActiveStatusEnums.ACTIVE, nextVersion));
        } else {
            outboxService.enqueueBookingEvent(
                    AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
                    buildEvent(room, propertyId, ActiveStatusEnums.INACTIVE, nextVersion));
        }
        outboxService.enqueueDurableCacheAndSearchSync(propertyId, true, property.getDataVersion());
        return "Updated successfully";
    }

    private BookingServiceKafkaEvent buildEvent(
            RoomEntity room, UUID propertyId, ActiveStatusEnums availabilityStatus, long roomVersion) {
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
                .roomVersion(roomVersion)
                .build();
    }
}
