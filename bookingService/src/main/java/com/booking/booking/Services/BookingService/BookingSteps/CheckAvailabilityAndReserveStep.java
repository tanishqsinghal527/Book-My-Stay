package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.Enums.ContextEnums;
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
public class CheckAvailabilityAndReserveStep implements IStep{

    private final AvailabilityRepo availabilityRepo;

    @Override
    @Transactional
    public boolean execute(HashMap<ContextEnums, Object> context) {
        UUID roomId=(UUID)context.get(ContextEnums.roomId);
        LocalDate checkInDate=(LocalDate)context.get(ContextEnums.checkInDate);
        LocalDate checkOutDate=(LocalDate)context.get(ContextEnums.checkOutDate);
        Long rowsUpdated=availabilityRepo.reserveInventory(roomId,checkInDate,checkOutDate);
        Long noOfDays= ChronoUnit.DAYS.between(checkInDate,checkOutDate);  // checkOutDate is not included
        if(rowsUpdated != noOfDays){
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return  false;
        }
        return true; // available
    }
}
