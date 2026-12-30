package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.DTO.AvailabilityResDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.Entities.AvailabilityEntity;
import com.booking.booking.Entities.ProcessedRoomEventEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Entities.RoomInventoryTombstoneEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Repositories.*;
import com.booking.booking.Services.BookingService.BookingSteps.CancelBookingReservation;
import com.booking.booking.Services.BookingService.IBookingModifyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvailabilityService implements IAvailabilityService {

    private static final int CALENDAR_WINDOW_DAYS = 10;

    private final AvailabilityRepo availabilityRepo;
    private final RoomAvailabilityRepo roomAvailabilityRepo;
    private final IBookingModifyService bookingModifyService;
    private final RoomInventoryTxHelper roomInventoryTxHelper;
    private final ProcessedRoomEventRepository processedRoomEventRepo;
    private final RoomInventoryTombstoneRepository tombstoneRepo;
    private final BookingRoomsRepo bookingRoomsRepo;
    private final CancelBookingReservation cancelBookingReservation;

    @Scheduled(cron = "0 47 5 * * *")
    @Transactional
    public void addAvailability() {
        log.info("Extending availability calendar window for active rooms");
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= CALENDAR_WINDOW_DAYS; i++) {
            availabilityRepo.updateAvailability(today.plusDays(i));
        }
        log.info("Availability calendar ensured through {}", today.plusDays(CALENDAR_WINDOW_DAYS));
    }

    private boolean isDuplicateEvent(UUID eventId) {
        return eventId != null && processedRoomEventRepo.existsById(eventId);
    }

    private void recordEventReceipt(UUID eventId, UUID roomId) {
        if (eventId != null) {
            processedRoomEventRepo.save(ProcessedRoomEventEntity.builder()
                    .eventId(eventId)
                    .roomId(roomId)
                    .processedAt(Instant.now())
                    .build());
        }
    }

    private boolean isStaleAgainstTombstone(UUID roomId, Long incomingVersion) {
        Optional<RoomInventoryTombstoneEntity> tombstoneOpt = tombstoneRepo.findById(roomId);
        if (tombstoneOpt.isEmpty()) {
            return false;
        }
        long tombstoneVersion = tombstoneOpt.get().getLastVersion();
        return incomingVersion == null || incomingVersion <= tombstoneVersion;
    }

    @Override
    public AvailabilityResDTO getAvailableDates(UUID roomId) {
        RoomAvailabilityEntity roomAvailabilityEntity = roomAvailabilityRepo.findByRoomId(roomId);
        if (roomAvailabilityEntity == null || roomAvailabilityEntity.getActiveStatus() != ActiveStatusEnums.ACTIVE) {
            return AvailabilityResDTO.builder().dates(Collections.emptyList()).build();
        }
        List<AvailabilityEntity> availableDates = availabilityRepo.findAvailableDates(roomId);
        List<LocalDate> dates = new ArrayList<>();
        for (AvailabilityEntity availability : availableDates) {
            dates.add(availability.getDate());
        }
        return AvailabilityResDTO.builder().dates(dates).build();
    }

    @Override
    public AvailabilityResDTO getUnavailableDates(UUID roomId) {
        List<AvailabilityEntity> bookedDates = availabilityRepo.findBookedDates(roomId);
        List<LocalDate> dates = new ArrayList<>();
        for (AvailabilityEntity availability : bookedDates) {
            dates.add(availability.getDate());
        }
        return AvailabilityResDTO.builder().dates(dates).build();
    }

    private void applyStockChange(RoomAvailabilityEntity entity, int newTotalStock) {
        if (newTotalStock <= 0) {
            throw new InvalidBookingException("Room stock must be positive");
        }
        int delta = newTotalStock - entity.getTotalNoOfRooms();
        if (delta == 0) {
            return;
        }
        List<AvailabilityEntity> futureRows = availabilityRepo.findFutureByRoomIdForUpdate(entity.getRoomId(), LocalDate.now());
        for (AvailabilityEntity row : futureRows) {
            if (row.getNoOfRoomsLeft() + delta < 0) {
                throw new IllegalStateException(
                        "Cannot reduce stock for room " + entity.getRoomId() + " to " + newTotalStock
                                + " because existing reservations on " + row.getDate() + " exceed the new stock");
            }
        }
        for (AvailabilityEntity row : futureRows) {
            row.setNoOfRoomsLeft(row.getNoOfRoomsLeft() + delta);
        }
        if (!futureRows.isEmpty()) {
            availabilityRepo.saveAll(futureRows);
        }
        entity.setTotalNoOfRooms(newTotalStock);
    }

    @Override
    @Transactional
    public String changeAvailabilityStatus(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null || dto.getRoomActiveStatus() == null) {
            throw new InvalidBookingException("roomId and roomActiveStatus are required");
        }
        if (isDuplicateEvent(dto.getEventId())) {
            return "Duplicate event ignored";
        }
        UUID roomId = dto.getRoomId();
        if (isStaleAgainstTombstone(roomId, dto.getRoomVersion())) {
            recordEventReceipt(dto.getEventId(), roomId);
            return "Ignored stale event for deleted room";
        }
        Optional<RoomAvailabilityEntity> optionalEntity = roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
        if (optionalEntity.isEmpty()) {
            if (dto.getRoomActiveStatus() == ActiveStatusEnums.ACTIVE && dto.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED) {
                return addRoomsForAvailability(dto);
            }
            recordEventReceipt(dto.getEventId(), roomId);
            return "Room inventory record not found; no changes made";
        }
        RoomAvailabilityEntity entity = optionalEntity.get();
        if (dto.getRoomVersion() != null && dto.getRoomVersion() <= entity.getLastAppliedVersion()) {
            recordEventReceipt(dto.getEventId(), roomId);
            return "Ignored out-of-order room event";
        }
        if (dto.getNoOfRooms() > 0 && dto.getNoOfRooms() != entity.getTotalNoOfRooms()) {
            applyStockChange(entity, dto.getNoOfRooms());
        }
        entity.setActiveStatus(dto.getRoomActiveStatus());
        if (dto.getRoomVersion() != null) {
            entity.setLastAppliedVersion(dto.getRoomVersion());
        }
        roomAvailabilityRepo.save(entity);
        if (dto.getRoomActiveStatus() == ActiveStatusEnums.ACTIVE) {
            roomInventoryTxHelper.seedInitialCalendar(roomId, entity.getTotalNoOfRooms(), CALENDAR_WINDOW_DAYS);
        }
        recordEventReceipt(dto.getEventId(), roomId);
        return "availability status changed successfully";
    }

    @Override
    @Transactional
    public String deleteRoomFromAvailability(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null) {
            throw new InvalidBookingException("roomId is required");
        }
        if (isDuplicateEvent(dto.getEventId())) {
            return "Duplicate event ignored";
        }
        UUID roomId = dto.getRoomId();
        // Lock master inventory first to serialize with reservations/activations (B03, B10)
        Optional<RoomAvailabilityEntity> masterOpt = roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
        long version = dto.getRoomVersion() != null
                ? dto.getRoomVersion()
                : masterOpt.map(m -> m.getLastAppliedVersion() + 1).orElse(1L);

        // Cancel unpaid RESERVED holds that reference this deleted room (B03)
        List<UUID> reservedBookingIds = bookingRoomsRepo.findReservedBookingIdsByRoomId(roomId);
        for (UUID bookingId : reservedBookingIds) {
            HashMap<ContextEnums, Object> cancelCtx = new HashMap<>();
            cancelCtx.put(ContextEnums.bookingId, bookingId);
            cancelBookingReservation.execute(cancelCtx);
        }

        // Cancel UPCOMING paid bookings referencing this room under booking lock (B04)
        bookingModifyService.cancelBookingByRoomId(roomId);

        // Record tombstone so late activation events cannot recreate deleted inventory (C01)
        tombstoneRepo.save(RoomInventoryTombstoneEntity.builder()
                .roomId(roomId)
                .lastVersion(version)
                .deletedAt(Instant.now())
                .build());

        availabilityRepo.deleteFutureByRoomId(roomId, LocalDate.now());
        roomAvailabilityRepo.deleteByRoomId(roomId);
        recordEventReceipt(dto.getEventId(), roomId);
        return "room deleted successfully";
    }

    @Override
    @Transactional
    public String addRoomsForAvailability(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null) {
            throw new InvalidBookingException("roomId is required");
        }
        if (dto.getRoomActiveStatus() != ActiveStatusEnums.ACTIVE || dto.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED) {
            throw new InvalidBookingException("room can't be added for booking");
        }
        if (dto.getNoOfRooms() <= 0) {
            throw new InvalidBookingException("Room stock must be positive");
        }
        if (isDuplicateEvent(dto.getEventId())) {
            return "Duplicate event ignored";
        }
        UUID roomId = dto.getRoomId();
        if (isStaleAgainstTombstone(roomId, dto.getRoomVersion())) {
            recordEventReceipt(dto.getEventId(), roomId);
            return "Ignored stale activation for deleted room";
        }

        // Attempt isolated insert FIRST without holding a conflicting outer lock (B08)
        boolean created = roomInventoryTxHelper.tryCreateMasterInventory(
                roomId, dto.getNoOfRooms(), dto.getRoomActiveStatus());
        RoomAvailabilityEntity entity = roomAvailabilityRepo.findByRoomIdForUpdate(roomId)
                .orElseThrow(() -> new InvalidBookingException("Failed to create or locate inventory for room " + roomId));
        if (!created) {
            if (dto.getRoomVersion() != null && dto.getRoomVersion() <= entity.getLastAppliedVersion()) {
                recordEventReceipt(dto.getEventId(), roomId);
                return "Ignored out-of-order room activation";
            }
            if (dto.getNoOfRooms() != entity.getTotalNoOfRooms()) {
                applyStockChange(entity, dto.getNoOfRooms());
            }
            entity.setActiveStatus(dto.getRoomActiveStatus());
        }
        if (dto.getRoomVersion() != null) {
            entity.setLastAppliedVersion(dto.getRoomVersion());
        }
        roomAvailabilityRepo.save(entity);
        // Always ensure complete calendar window on create, retry, and reactivation (B09)
        roomInventoryTxHelper.seedInitialCalendar(roomId, entity.getTotalNoOfRooms(), CALENDAR_WINDOW_DAYS);
        recordEventReceipt(dto.getEventId(), roomId);
        return created
                ? "Room registered successfully. Initial availability calendar generated."
                : "Room inventory reactivated successfully.";
    }
}
