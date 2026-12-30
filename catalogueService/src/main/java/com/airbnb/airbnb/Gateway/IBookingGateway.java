package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface IBookingGateway {

    // TODO: WRONG URL - bookingService AvailabilityController maps DELETE /api/v1/bookings/internal/availability/rooms/ (with trailing slash)
    @HTTP(method = "DELETE", path = "/api/v1/bookings/internal/availability/rooms", hasBody = true)
    public Call<ResponseBody> deleteRoomFromAvailability(@Body BookingServiceKafkaEvent event);


    @POST("/api/v1/bookings/internal/availability/rooms")
    public Call<ResponseBody> addRoomsForAvailability(@Body BookingServiceKafkaEvent event);

    // inter service communication api
    @PATCH("/api/v1/bookings/internal/availability/rooms/status")
    public Call<ResponseBody> changeAvailabilityStatus(@Body BookingServiceKafkaEvent event);
}
