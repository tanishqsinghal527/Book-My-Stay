package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Entities.InventoryRepairTaskEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Entities.RoomInventoryTombstoneEntity;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class CancelBookingReservation implements IStep {

    private final BookingRepo bookingRepo;
    private final BookingRoomsRepo bookingRoomsRepo;
    private final AvailabilityRepo availabilityRepo;
    private final RoomInventoryTombstoneRepository tombstoneRepo;
    private final InventoryRepairTaskRepository repairTaskRepo;
    private final RoomAvailabilityRepo roomAvailabilityRepo;

    @Override
    @Transactional
    public boolean execute(HashMap<ContextEnums, Object> context) {
        UUID bookingId = (UUID) context.get(ContextEnums.bookingId);
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found"));
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED) {
            log.info("Booking {} is not in RESERVED state (current={})", bookingId, booking.getBookingStatus());
            return false;
        }
        booking.setBookingStatus(BookingStatusEnums.RESERVED_CANCELLED);
        bookingRepo.save(booking);
        List<BookingRoomsEntity> bookingRooms = bookingRoomsRepo.findByBookingId(bookingId);
        int rowsAffected = bookingRoomsRepo.updateStayStatusByBookingId(bookingId, StayStatusEnums.RESERVED_CANCELLED.name());
        log.info("Updated {} bookingRooms rows to RESERVED_CANCELLED for booking {}", rowsAffected, bookingId);
        updateAvailability(bookingRooms);
        return true;
    }

    public void updateAvailability(List<BookingRoomsEntity> bookingRoomsEntities) {
        for (BookingRoomsEntity bookingRooms : bookingRoomsEntities) {
            LocalDate checkInDate = bookingRooms.getCheckInDate();
            LocalDate checkOutDate = bookingRooms.getCheckOutDate();
            UUID roomId = bookingRooms.getRoomId();
            int quantity = bookingRooms.getNoOfRooms();
            long noOfNights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
            if (quantity <= 0 || noOfNights <= 0) {
                repairTaskRepo.save(InventoryRepairTaskEntity.builder()
                        .bookingId(bookingRooms.getBookingId())
                        .roomId(roomId)
                        .checkInDate(checkInDate)
                        .checkOutDate(checkOutDate)
                        .expectedNights(noOfNights)
                        .updatedNights(0)
                        .quantity(quantity)
                        .reason("Corrupt booking room quantity or date range during reservation cancellation")
                        .build());
                continue;
            }
            boolean isDeleted = tombstoneRepo.findById(roomId)
                    .map(RoomInventoryTombstoneEntity::isDeleted)
                    .orElse(false);
            if (isDeleted) {
                log.info("Room {} is retired/tombstoned; skipping inventory release", roomId);
                continue;
            }
            Optional<RoomAvailabilityEntity> masterOpt = roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
            int rowsUpdated = masterOpt.isPresent()
                    ? availabilityRepo.releaseReservationBounded(
                            roomId, checkInDate, checkOutDate, quantity, masterOpt.get().getTotalNoOfRooms())
                    : availabilityRepo.releaseReservation(roomId, checkInDate, checkOutDate, quantity);
            if (rowsUpdated != noOfNights) {
                log.warn("Mismatch releasing inventory for roomId {} ({} to {}): expected {} updated {}",
                        roomId, checkInDate, checkOutDate, noOfNights, rowsUpdated);
                repairTaskRepo.save(InventoryRepairTaskEntity.builder()
                        .bookingId(bookingRooms.getBookingId())
                        .roomId(roomId)
                        .checkInDate(checkInDate)
                        .checkOutDate(checkOutDate)
                        .expectedNights(noOfNights)
                        .updatedNights(rowsUpdated)
                        .quantity(quantity)
                        .reason("Partial inventory release mismatch during reservation cancellation")
                        .build());
            }
        }
    }
}
