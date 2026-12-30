package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.DTO.AvailabilityResDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.Entities.AvailabilityEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Entities.RoomInventoryTombstoneEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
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

    /**
     * Atomically claims the event receipt inside the current transaction (C02).
     * Returns true if this delivery claimed ownership, false if it is a duplicate.
     * Because it shares the outer transaction, any later rollback removes the receipt.
     */
    private boolean claimEventReceipt(UUID eventId, UUID roomId) {
        if (eventId == null) {
            return true;
        }
        int inserted = processedRoomEventRepo.insertIgnoreReceipt(eventId, roomId, Instant.now());
        return inserted > 0;
    }

    private Optional<RoomInventoryTombstoneEntity> findVersionRecord(UUID roomId) {
        return tombstoneRepo.findById(roomId);
    }

    private boolean isStaleAgainstVersionRecord(RoomInventoryTombstoneEntity record, Long incomingVersion) {
        if (record == null) {
            return false;
        }
        long highWater = record.getLastVersion();
        if (record.isDeleted()) {
            return incomingVersion == null || incomingVersion <= highWater;
        }
        return incomingVersion != null && incomingVersion <= highWater;
    }

    private void upsertVersionHighWater(UUID roomId, long version, boolean deleted) {
        Optional<RoomInventoryTombstoneEntity> existingOpt = tombstoneRepo.findById(roomId);
        if (existingOpt.isPresent()) {
            RoomInventoryTombstoneEntity existing = existingOpt.get();
            existing.setLastVersion(Math.max(existing.getLastVersion(), version));
            if (deleted) {
                existing.setDeleted(true);
                existing.setDeletedAt(Instant.now());
            }
            tombstoneRepo.save(existing);
        } else {
            tombstoneRepo.save(RoomInventoryTombstoneEntity.builder()
                    .roomId(roomId)
                    .lastVersion(version)
                    .deleted(deleted)
                    .deletedAt(deleted ? Instant.now() : null)
                    .build());
        }
    }

    @Override
    public AvailabilityResDTO getAvailableDates(UUID roomId) {
        RoomAvailabilityEntity roomAvailabilityEntity = roomAvailabilityRepo.findByRoomId(roomId);
        if (roomAvailabilityEntity == null || roomAvailabilityEntity.getActiveStatus() != ActiveStatusEnums.ACTIVE) {
            return AvailabilityResDTO.builder().dates(Collections.emptyList()).build();
        }
        LocalDate today = LocalDate.now();
        LocalDate horizon = today.plusDays(CALENDAR_WINDOW_DAYS);
        List<AvailabilityEntity> availableDates = availabilityRepo.findAvailableDatesInWindow(roomId, today, horizon);
        List<LocalDate> dates = availableDates.stream().map(AvailabilityEntity::getDate).toList();
        return AvailabilityResDTO.builder().dates(dates).build();
    }

    @Override
    public AvailabilityResDTO getUnavailableDates(UUID roomId) {
        RoomAvailabilityEntity roomAvailabilityEntity = roomAvailabilityRepo.findByRoomId(roomId);
        if (roomAvailabilityEntity == null || roomAvailabilityEntity.getActiveStatus() != ActiveStatusEnums.ACTIVE) {
            return AvailabilityResDTO.builder().dates(Collections.emptyList()).build();
        }
        LocalDate today = LocalDate.now();
        LocalDate horizon = today.plusDays(CALENDAR_WINDOW_DAYS);
        List<AvailabilityEntity> bookedDates = availabilityRepo.findBookedDatesInWindow(roomId, today, horizon);
        List<LocalDate> dates = bookedDates.stream().map(AvailabilityEntity::getDate).toList();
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
                        "STOCK_CONFLICT: Cannot reduce stock for room " + entity.getRoomId() + " to " + newTotalStock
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
        UUID roomId = dto.getRoomId();
        if (!claimEventReceipt(dto.getEventId(), roomId)) {
            return "Duplicate event ignored";
        }
        RoomInventoryTombstoneEntity versionRecord = findVersionRecord(roomId).orElse(null);
        if (isStaleAgainstVersionRecord(versionRecord, dto.getRoomVersion())) {
            return versionRecord != null && versionRecord.isDeleted()
                    ? "Ignored stale event for deleted room"
                    : "Ignored out-of-order room event";
        }
        Optional<RoomAvailabilityEntity> optionalEntity = roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
        if (optionalEntity.isEmpty()) {
            if (dto.getRoomActiveStatus() == ActiveStatusEnums.ACTIVE
                    && dto.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED) {
                return applyAddRoomsInternal(dto);
            }
            // Persist high-water version even when inventory is absent so late ACTIVE v1 cannot resurrect it (C01)
            if (dto.getRoomVersion() != null) {
                upsertVersionHighWater(roomId, dto.getRoomVersion(), false);
            }
            throw new NotFoundException("MISSING_MASTER: Room inventory record not found for roomId " + roomId);
        }
        RoomAvailabilityEntity entity = optionalEntity.get();
        if (dto.getRoomVersion() != null && dto.getRoomVersion() <= entity.getLastAppliedVersion()) {
            return "Ignored out-of-order room event";
        }
        if (dto.getNoOfRooms() > 0 && dto.getNoOfRooms() != entity.getTotalNoOfRooms()) {
            applyStockChange(entity, dto.getNoOfRooms());
        }
        entity.setActiveStatus(dto.getRoomActiveStatus());
        if (dto.getRoomVersion() != null) {
            entity.setLastAppliedVersion(dto.getRoomVersion());
            upsertVersionHighWater(roomId, dto.getRoomVersion(), false);
        }
        roomAvailabilityRepo.save(entity);
        if (dto.getRoomActiveStatus() == ActiveStatusEnums.ACTIVE) {
            roomInventoryTxHelper.seedInitialCalendar(roomId, entity.getTotalNoOfRooms(), CALENDAR_WINDOW_DAYS);
        }
        return "availability status changed successfully";
    }

    @Override
    @Transactional
    public String deleteRoomFromAvailability(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null) {
            throw new InvalidBookingException("roomId is required");
        }
        UUID roomId = dto.getRoomId();
        if (!claimEventReceipt(dto.getEventId(), roomId)) {
            return "Duplicate event ignored";
        }
        // Reject stale deletes BEFORE cancelling any holds/bookings or lowering tombstones (C01)
        RoomInventoryTombstoneEntity existingVersion = findVersionRecord(roomId).orElse(null);
        if (existingVersion != null && dto.getRoomVersion() != null
                && dto.getRoomVersion() <= existingVersion.getLastVersion()) {
            return "Ignored stale delete event";
        }
        // Lock master inventory first to serialize with reservations/activations/confirmations (B03, B10)
        Optional<RoomAvailabilityEntity> masterOpt = roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
        if (masterOpt.isPresent() && dto.getRoomVersion() != null
                && dto.getRoomVersion() <= masterOpt.get().getLastAppliedVersion()) {
            return "Ignored stale delete event";
        }
        long currentMax = Math.max(
                existingVersion != null ? existingVersion.getLastVersion() : 0L,
                masterOpt.map(RoomAvailabilityEntity::getLastAppliedVersion).orElse(0L));
        long deleteVersion = dto.getRoomVersion() != null
                ? Math.max(dto.getRoomVersion(), currentMax)
                : currentMax + 1L;

        // Cancel unpaid RESERVED holds that reference this deleted room (B03)
        List<UUID> reservedBookingIds = bookingRoomsRepo.findReservedBookingIdsByRoomId(roomId);
        for (UUID bookingId : reservedBookingIds) {
            HashMap<ContextEnums, Object> cancelCtx = new HashMap<>();
            cancelCtx.put(ContextEnums.bookingId, bookingId);
            cancelBookingReservation.execute(cancelCtx);
        }

        // Cancel UPCOMING paid bookings referencing this room under unified lock order (B04)
        bookingModifyService.cancelBookingByRoomId(roomId);

        // Preserve monotonic tombstone high-water mark (C01)
        upsertVersionHighWater(roomId, deleteVersion, true);

        availabilityRepo.deleteFutureByRoomId(roomId, LocalDate.now());
        roomAvailabilityRepo.deleteByRoomId(roomId);
        return "room deleted successfully";
    }

    @Override
    @Transactional
    public String addRoomsForAvailability(RoomEventInterserviceDTO dto) {
        if (dto == null || dto.getRoomId() == null) {
            throw new InvalidBookingException("roomId is required");
        }
        if (dto.getRoomActiveStatus() != ActiveStatusEnums.ACTIVE
                || dto.getRoomVerificationStatus() != VerificationStatusEnums.VERIFIED) {
            throw new InvalidBookingException("room can't be added for booking");
        }
        if (dto.getNoOfRooms() <= 0) {
            throw new InvalidBookingException("Room stock must be positive");
        }
        if (!claimEventReceipt(dto.getEventId(), dto.getRoomId())) {
            return "Duplicate event ignored";
        }
        return applyAddRoomsInternal(dto);
    }

    private String applyAddRoomsInternal(RoomEventInterserviceDTO dto) {
        UUID roomId = dto.getRoomId();
        RoomInventoryTombstoneEntity versionRecord = findVersionRecord(roomId).orElse(null);
        if (isStaleAgainstVersionRecord(versionRecord, dto.getRoomVersion())) {
            return versionRecord != null && versionRecord.isDeleted()
                    ? "Ignored stale activation for deleted room"
                    : "Ignored out-of-order room activation";
        }

        long incomingVersion = dto.getRoomVersion() != null ? dto.getRoomVersion() : 0L;
        UUID candidateId = UUID.randomUUID();
        // Single-transaction ON DUPLICATE KEY UPDATE avoids S->X deadlocks, rollback-only contexts,
        // and useAffectedRows ambiguity (B08, B09)
        roomInventoryTxHelper.ensureMasterInventory(
                candidateId, roomId, dto.getNoOfRooms(), dto.getRoomActiveStatus(), incomingVersion);
        RoomAvailabilityEntity entity = roomAvailabilityRepo.findByRoomIdForUpdate(roomId)
                .orElseThrow(() -> new InvalidBookingException("Failed to create or locate inventory for room " + roomId));
        boolean created = candidateId.equals(entity.getId());
        if (!created) {
            if (dto.getRoomVersion() != null && dto.getRoomVersion() <= entity.getLastAppliedVersion()) {
                return "Ignored out-of-order room activation";
            }
            if (dto.getNoOfRooms() != entity.getTotalNoOfRooms()) {
                applyStockChange(entity, dto.getNoOfRooms());
            }
            entity.setActiveStatus(dto.getRoomActiveStatus());
        }
        if (dto.getRoomVersion() != null) {
            entity.setLastAppliedVersion(Math.max(entity.getLastAppliedVersion(), dto.getRoomVersion()));
            upsertVersionHighWater(roomId, entity.getLastAppliedVersion(), false);
        }
        roomAvailabilityRepo.save(entity);
        // Seed missing calendar nights in the SAME transaction as master creation and event receipt (B09)
        roomInventoryTxHelper.seedInitialCalendar(roomId, entity.getTotalNoOfRooms(), CALENDAR_WINDOW_DAYS);
        return created
                ? "Room registered successfully. Initial availability calendar generated."
                : "Room inventory reactivated successfully.";
    }
}
