package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Repositories.AvailabilityRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckAvailabilityAndReserveStep implements IStep {

    private final AvailabilityRepo availabilityRepo;

    @Override
    @Transactional
    public boolean execute(HashMap<ContextEnums, Object> context) {
        UUID roomId = (UUID) context.get(ContextEnums.roomId);
        LocalDate checkInDate = (LocalDate) context.get(ContextEnums.checkInDate);
        LocalDate checkOutDate = (LocalDate) context.get(ContextEnums.checkOutDate);
        int quantity = context.containsKey(ContextEnums.noOfRooms)
                ? (int) context.get(ContextEnums.noOfRooms)
                : 1;
        if (quantity <= 0) {
            throw new InvalidBookingException("noOfRooms must be greater than 0");
        }
        long noOfDays = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
        if (noOfDays <= 0) {
            throw new InvalidBookingException("checkOutDate must be after checkInDate");
        }
        int rowsUpdated = availabilityRepo.reserveInventory(roomId, checkInDate, checkOutDate, quantity);
        if (rowsUpdated != noOfDays) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return false;
        }
        return true;
    }
}
