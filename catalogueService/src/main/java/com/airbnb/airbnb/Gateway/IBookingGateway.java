package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import retrofit2.Call;
import retrofit2.http.*;

import java.util.UUID;

public interface IBookingGateway {

    @DELETE("/api/v1/bookings/internal/availability/rooms")
    public Call<String> deleteRoomFromAvailability(@Body BookingServiceKafkaEvent event);


    @POST("/api/v1/bookings/internal/availability/rooms")
    public Call<String> addRoomsForAvailability(@Body BookingServiceKafkaEvent event);

    // inter service communication api
    @PATCH("/api/v1/bookings/internal/availability/rooms/status")
    public Call<String> changeAvailabilityStatus(@Body BookingServiceKafkaEvent event);
}
