package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Events.PropertyCacheSyncEvent;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class DeleteRoom implements IRoomSteps {

    private final RoomRepository roomRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final PropertyRepository propertyRepository;
    private final OutboxService outboxService;
    private final ImageCleanupService imageCleanupService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID roomId = (UUID) context.get("roomId");
        RoomEntity room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NotFoundException("Room with Id: " + roomId + " not found"));
        UUID hostId = (UUID) context.get("hostId");
        if (!room.getProperty().getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this room");
        }
        if (registrationStepStatusService.getRegistrationStatusEnums(roomId) != RegistrationStatusEnums.COMPLETED) {
            throw new InvalidException("Registration not completed so you can only cancel registration");
        }

        PropertyEntity property = room.getProperty();
        UUID propertyId = property.getId();
        Set<String> imagePublicIds = imageCleanupService.collectRoomImagePublicIds(room);

        BookingServiceKafkaEvent deleteEvent = BookingServiceKafkaEvent.builder()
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
                .roomActiveStatus(room.getActiveStatusEnums())
                .roomVerificationStatus(room.getRoomVerificationStatus())
                .build();

        property.getRooms().remove(room);
        propertyRepository.save(property);
        roomRepository.delete(room);

        for (String publicId : imagePublicIds) {
            outboxService.enqueueImageDeletion(publicId);
        }
        outboxService.enqueueBookingEvent(AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC, deleteEvent);
        eventPublisher.publishEvent(new PropertyCacheSyncEvent(propertyId, false, true));
        return "Room deleted successfully";
    }
}
