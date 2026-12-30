package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Repositories.AvailabilityRepo;
import com.booking.booking.Repositories.RoomAvailabilityRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoomInventoryTxHelper {

    private final RoomAvailabilityRepo roomAvailabilityRepo;
    private final AvailabilityRepo availabilityRepo;

    /**
     * Atomically upserts the master inventory record inside the caller's transaction
     * using ON DUPLICATE KEY UPDATE (acquires immediate X-lock, preventing InnoDB S->X deadlocks).
     * Callers compare the returned entity's id against candidateId to detect creation regardless of
     * JDBC useAffectedRows setting (B08, B09).
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void ensureMasterInventory(UUID candidateId, UUID roomId, int totalNoOfRooms, ActiveStatusEnums status, long version) {
        roomAvailabilityRepo.insertIgnoreMaster(
                candidateId, roomId, totalNoOfRooms, status.name(), version);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean tryCreateMasterInventory(UUID roomId, int totalNoOfRooms, ActiveStatusEnums status, long version) {
        UUID candidateId = UUID.randomUUID();
        ensureMasterInventory(candidateId, roomId, totalNoOfRooms, status, version);
        return roomAvailabilityRepo.findByRoomIdForUpdate(roomId)
                .map(e -> candidateId.equals(e.getId()))
                .orElse(false);
    }

    /**
     * Seeds every missing calendar night inside the caller's transaction using INSERT IGNORE
     * so master creation, version update, calendar seeding, and event receipt commit atomically (B09).
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void seedInitialCalendar(UUID roomId, int totalNoOfRooms, int daysAhead) {
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= daysAhead; i++) {
            LocalDate date = today.plusDays(i);
            availabilityRepo.insertMissingDateIgnore(UUID.randomUUID(), roomId, date, totalNoOfRooms);
        }
    }
}
