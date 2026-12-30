package com.airbnb.airbnb.Services.Final.RoomService;

import com.airbnb.airbnb.Configuration.AddPropertyKafkaConfig;
import com.airbnb.airbnb.DTO.AddAmenitiesReqDTO;
import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.DTO.RoomDTOS.*;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RoomStepsEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.RoomService.Steps.IRoomSteps;
import com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService.IVerificationService;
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
    private final PropertyRepository propertyRepository;
    private final OutboxService outboxService;

    private void enqueueDurableSync(UUID roomId, boolean refreshFeed) {
        RoomEntity room = roomRepository.findById(roomId).orElse(null);
        if (room != null && room.getProperty() != null) {
            PropertyEntity property = propertyRepository.findByIdForUpdate(room.getProperty().getId())
                    .orElse(room.getProperty());
            property.bumpVersion();
            propertyRepository.save(property);
            outboxService.enqueueDurableCacheAndSearchSync(property.getId(), refreshFeed, property.getDataVersion());
        }
    }

    /**
     * Advances confirmedStock ONLY when BookingService acknowledges the matching/newer version (B05).
     */
    @Transactional
    public void confirmStockSynced(UUID roomId, int syncedStock, Long roomVersion) {
        roomRepository.findByIdForUpdate(roomId).ifPresent(room -> {
            if (roomVersion != null && room.getConfirmedStockVersion() != null
                    && roomVersion < room.getConfirmedStockVersion()) {
                return;
            }
            room.setConfirmedStock(syncedStock);
            if (roomVersion != null) {
                room.setConfirmedStockVersion(roomVersion);
            }
            if (room.getPendingStockVersion() == null
                    || (roomVersion != null && roomVersion >= room.getPendingStockVersion())) {
                room.setNoOfRooms(syncedStock);
                room.setRequestedStock(null);
                room.setPendingStockVersion(null);
                room.setStockSyncStatus("SYNCED");
                room.setLastStockError(null);
            }
            roomRepository.save(room);
        });
    }

    /**
     * Reverts stock ONLY back to last Booking-acknowledged confirmedStock, and ignores stale rejections
     * so 10 -> 5 -> 4 never restores unconfirmed 5 when 4 is rejected (B05).
     */
    @Transactional
    public void revertRejectedStockChange(UUID roomId, Long rejectedVersion, String reason) {
        roomRepository.findByIdForUpdate(roomId).ifPresent(room -> {
            if (room.getPendingStockVersion() != null && rejectedVersion != null
                    && rejectedVersion < room.getPendingStockVersion()) {
                log.info("Ignoring stale stock rejection v{} for roomId={} (active pending v{})",
                        rejectedVersion, roomId, room.getPendingStockVersion());
                return;
            }
            if (room.getConfirmedStock() != null) {
                room.setNoOfRooms(room.getConfirmedStock());
            }
            room.setRequestedStock(null);
            room.setPendingStockVersion(null);
            room.setStockSyncStatus("REJECTED");
            String msg = reason != null && reason.length() > 500 ? reason.substring(0, 500) : reason;
            room.setLastStockError(msg);
            room.nextRoomVersion();
            roomRepository.save(room);
            enqueueDurableSync(roomId, true);
        });
    }

    @Transactional
    @Override
    public String modifyRoomType(UUID hostId, UUID roomId, AddRoomTypeReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("hostId", hostId);
        context.put("roomType", dto.getRoomType());
        roomStepObj.get(RoomStepsEnums.ADD_ROOM_TYPE).execute(context);
        enqueueDurableSync(roomId, false);
        return "Room type modified successfully";
    }

    @Transactional
    @Override
    public String modifyRoomBasicDetails(UUID hostId, UUID roomId, AddRoomBasicDetailsReqDTO dto) {
        // Lock room to serialize version increments & separate confirmed vs requested stock (B05, C01)
        RoomEntity before = roomRepository.findByIdForUpdate(roomId).orElse(null);
        Integer baseConfirmed = before != null
                ? (before.getConfirmedStock() != null ? before.getConfirmedStock() : before.getNoOfRooms())
                : null;
        Integer previousValue = before != null ? before.getNoOfRooms() : null;
        if (before != null && before.getConfirmedStock() == null) {
            before.setConfirmedStock(baseConfirmed);
            roomRepository.save(before);
        }

        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("roomDescription", dto.getRoomDescription());
        context.put("noOfRooms", dto.getNoOfRooms());
        context.put("noOfBedrooms", dto.getNoOfBedrooms());
        context.put("noOfBathrooms", dto.getNoOfBathrooms());
        context.put("hostId", hostId);
        roomStepObj.get(RoomStepsEnums.ADD_ROOM_BASIC_DETAILS).execute(context);

        RoomEntity updated = roomRepository.findByIdForUpdate(roomId).orElse(null);
        if (updated != null && updated.getProperty() != null
                && previousValue != null && dto.getNoOfRooms() != previousValue
                && updated.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED) {
            // Preserve true Booking-confirmed stock; never overwrite it with a prior unconfirmed edit (B05)
            if (updated.getConfirmedStock() == null && baseConfirmed != null) {
                updated.setConfirmedStock(baseConfirmed);
            }
            updated.setRequestedStock(updated.getNoOfRooms());
            long nextVersion = updated.nextRoomVersion();
            updated.setPendingStockVersion(nextVersion);
            updated.setStockSyncStatus("PENDING");
            updated.setLastStockError(null);
            roomRepository.save(updated);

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
                    .noOfRooms(updated.getRequestedStock())
                    .pricePerNight(updated.getPricePerNight())
                    .roomThumbnailImageURL(updated.getRoomThumbnailImageURL())
                    .roomActiveStatus(updated.getActiveStatusEnums())
                    .roomVerificationStatus(updated.getRoomVerificationStatus())
                    .roomVersion(nextVersion)
                    .build();
            outboxService.enqueueBookingEvent(
                    AddPropertyKafkaConfig.CHANGE_AVAILABILITY_STATUS_FROM_AVAILABILITY_TOPIC,
                    stockEvent);
        }

        enqueueDurableSync(roomId, false);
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
        roomStepObj.get(RoomStepsEnums.ADD_ROOM_ACCOMMODATION).execute(context);
        enqueueDurableSync(roomId, false);
        return "accommodation details modified";
    }

    @Transactional
    @Override
    public String modifyRoomAmenities(UUID hostId, UUID roomId, AddAmenitiesReqDTO dto) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("amenityIds", dto.getAmenityIds());
        context.put("hostId", hostId);
        roomStepObj.get(RoomStepsEnums.ADD_ROOM_AMENITIES).execute(context);
        enqueueDurableSync(roomId, false);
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
        roomStepObj.get(RoomStepsEnums.ADD_ROOM_IMAGES).execute(context);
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
        roomStepObj.get(RoomStepsEnums.ADD_ROOM_PRICES).execute(context);
        enqueueDurableSync(roomId, true);
        return "prices modified";
    }

    @Transactional
    @Override
    public String cancelRoomRegistration(UUID hostId, UUID registrationId) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("registrationId", registrationId);
        map.put("hostId", hostId);
        return roomStepObj.get(RoomStepsEnums.CANCEL_ROOM_REGISTRATION).execute(map);
    }

    @Transactional
    @Override
    public String deleteRoomById(UUID hostId, UUID roomId) {
        HashMap<String, Object> context = new HashMap<>();
        context.put("roomId", roomId);
        context.put("hostId", hostId);
        roomStepObj.get(RoomStepsEnums.DELETE_ROOM).execute(context);
        return "Room deleted successfully";
    }
}
