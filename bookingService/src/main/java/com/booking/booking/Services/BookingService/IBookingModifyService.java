package com.booking.booking.Services.BookingService;

import java.util.UUID;

public interface IBookingModifyService {


    public String cancelRoomByGuest(UUID guestId,UUID bookingId,UUID roomId);

    public String cancelRoomByHost(UUID hostId,UUID bookingId,UUID roomId);

    // no need of controller as should always be called by AVAILABILITY service
    public void cancelBookingByRoomId(UUID roomId);

    public String checkIn(UUID hostId,UUID bookingId,UUID roomId);

    public String checkOut(UUID hostId,UUID bookingId,UUID roomId);
    }
