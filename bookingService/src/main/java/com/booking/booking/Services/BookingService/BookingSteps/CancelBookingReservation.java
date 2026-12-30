package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.AvailabilityRepo;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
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
            if (quantity <= 0) {
                log.warn("Skipping availability release for roomId {} with non-positive quantity {}", roomId, quantity);
                continue;
            }
            int rowsUpdated = availabilityRepo.releaseReservation(roomId, checkInDate, checkOutDate, quantity);
            long noOfNights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
            if (rowsUpdated != noOfNights) {
                log.warn("Expected {} nights released for roomId {} ({} to {}), actually updated {}",
                        noOfNights, roomId, checkInDate, checkOutDate, rowsUpdated);
            }
        }
    }
}
