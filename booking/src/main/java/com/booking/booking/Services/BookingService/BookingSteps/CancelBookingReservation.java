package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.Entities.AvailabilityEntity;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.AvailabilityRepo;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class CancelBookingReservation implements IStep{

    private final BookingRepo bookingRepo;
    private final BookingRoomsRepo bookingRoomsRepo;
    private final AvailabilityRepo availabilityRepo;

    @Override
    public boolean execute(HashMap<ContextEnums, Object> context) {
        UUID bookingId=(UUID) context.get(ContextEnums.bookingId);
        BookingEntity booking=bookingRepo.findById(bookingId)
                .orElseThrow(()->new NotFoundException("Booking with id: "+bookingId+" not found"));
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED ) {
            log.info("booking with id: "+bookingId+" is not in reserved state");
            return false;
        }
        booking.setBookingStatus(BookingStatusEnums.RESERVED_CANCELLED);
        bookingRepo.save(booking);
        List<BookingRoomsEntity> bookingRooms=bookingRoomsRepo.findByBookingId(bookingId);
        int rowsAffected=bookingRoomsRepo.updateStayStatusByBookingId(bookingId, StayStatusEnums.RESERVED_CANCELLED.name());
        log.info("{} row affected",rowsAffected);
        updateAvailability(bookingRooms);
        return true;
    }

    public void updateAvailability(List<BookingRoomsEntity> bookingRoomsEntities){
        for(BookingRoomsEntity bookingRooms : bookingRoomsEntities){
            LocalDate checkInDate=bookingRooms.getCheckInDate();
            LocalDate checkOutDate=bookingRooms.getCheckOutDate();
            UUID roomId=bookingRooms.getRoomId();
            long rowsUpdated=availabilityRepo.releaseReservation(roomId,checkInDate,checkOutDate);
            Long noOfNights = ChronoUnit.DAYS.between(checkInDate,checkOutDate);
            if(rowsUpdated!=noOfNights){
                log.info("all nights are not updated for roomId: "+roomId+" between checkInDate: "+checkInDate+ " and checkOutDate: "+checkOutDate);
            }else {
                log.info("all nights updated");
            }
        }
    }

}
