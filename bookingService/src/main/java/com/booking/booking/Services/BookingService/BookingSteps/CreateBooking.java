package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.DTO.ContextDTO.CreateBookingContextDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.ContextEnums;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateBooking implements IStep{

    private final BookingRepo bookingRepo;

    @Override
    @Transactional
    public boolean execute(HashMap<ContextEnums, Object> context) {
        BookingEntity booking=createBookingEntity(context);
        booking=bookingRepo.save(booking);
        UUID bookingId=booking.getId();
        context.put(ContextEnums.bookingId,bookingId);
        return true;
    }

    private BookingEntity createBookingEntity(HashMap<ContextEnums,Object> context){
        CreateBookingContextDTO dto=(CreateBookingContextDTO) context.get(ContextEnums.createBookingContextDTO);
        return BookingEntity.builder()
                .guestId(dto.getUserId())
                .hostId(dto.getHostId())
                .propertyId((dto.getPropertyId()))
                .totalNoOfRooms(dto.getTotalNoOfRooms())
                .totalPayableAmount(dto.getTotalPrice())
                .convenienceFee(dto.getConvenienceFee())
                .build();
    }

}
