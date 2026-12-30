package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class DeleteProperty implements IStep {

    private final PropertyRepository propertyRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final OutboxService outboxService;
    private final ImageCleanupService imageCleanupService;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId = (UUID) map.get("propertyId");
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with Id: " + propertyId + " not found"));
        UUID hostId = (UUID) map.get("hostId");
        if (!property.getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        if (registrationStepStatusService.getRegistrationStatusEnums(propertyId) != RegistrationStatusEnums.COMPLETED) {
            throw new InvalidException("Registration not completed so you can only cancel registration, not delete the property");
        }

        List<RoomEntity> rooms = property.getRooms() != null ? new ArrayList<>(property.getRooms()) : List.of();
        Set<String> imagePublicIdsToDelete = imageCleanupService.collectPropertyAndRoomImagePublicIds(property);

        property.bumpVersion();
        long deleteVersion = property.getDataVersion() != null ? property.getDataVersion() : 1L;
        propertyRepository.delete(property);

        for (String publicId : imagePublicIdsToDelete) {
            outboxService.enqueueImageDeletion(publicId);
        }
        deleteRoomFromAvailabilityProduceEvent(propertyId, rooms);
        outboxService.enqueueDurableCacheAndSearchSync(propertyId, true, deleteVersion);
        return true;
    }

    private void deleteRoomFromAvailabilityProduceEvent(UUID propertyId, List<RoomEntity> rooms) {
        for (RoomEntity room : rooms) {
            long nextVersion = room.nextRoomVersion();
            BookingServiceKafkaEvent event = BookingServiceKafkaEvent.builder()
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
                    .roomVersion(nextVersion)
                    .build();
            outboxService.enqueueBookingEvent(AddPropertyKafkaConfig.DELETE_ROOM_FROM_AVAILABILITY_TOPIC, event);
            log.info("Enqueued delete-room event for roomId={}", room.getId());
        }
    }
}
