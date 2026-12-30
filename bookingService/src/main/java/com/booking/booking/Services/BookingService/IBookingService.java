package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveResDTO;

import java.util.UUID;

public interface IBookingService {

    public ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto);

    default ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto, String idempotencyKey) {
        return createBooking(guestId, dto);
    }

    public String cancelBookingReservation(UUID bookingId);
}
