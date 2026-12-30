package com.booking.booking.Services.AvailabilityService;

import com.booking.booking.Entities.AvailabilityEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Repositories.AvailabilityRepo;
import com.booking.booking.Repositories.RoomAvailabilityRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean tryCreateMasterInventory(UUID roomId, int totalNoOfRooms, ActiveStatusEnums status) {
        try {
            RoomAvailabilityEntity entity = RoomAvailabilityEntity.builder()
                    .roomId(roomId)
                    .totalNoOfRooms(totalNoOfRooms)
                    .activeStatus(status)
                    .build();
            roomAvailabilityRepo.saveAndFlush(entity);
            return true;
        } catch (DataIntegrityViolationException ex) {
            String msg = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage().toLowerCase() : "";
            if (msg.contains("duplicate") || msg.contains("unique") || msg.contains("uk_available_rooms_room_id")) {
                return false;
            }
            throw ex;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void seedInitialCalendar(UUID roomId, int totalNoOfRooms, int daysAhead) {
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= daysAhead; i++) {
            LocalDate date = today.plusDays(i);
            if (availabilityRepo.findByRoomIdAndDate(roomId, date) == null) {
                try {
                    availabilityRepo.saveAndFlush(AvailabilityEntity.builder()
                            .roomId(roomId)
                            .date(date)
                            .noOfRoomsLeft(totalNoOfRooms)
                            .build());
                } catch (DataIntegrityViolationException ignored) {
                    // Concurrent creation for same (roomId, date) — keep existing row
                }
            }
        }
    }
}
