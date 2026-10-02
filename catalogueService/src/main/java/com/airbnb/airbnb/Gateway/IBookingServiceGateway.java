package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;

import java.util.UUID;

public interface IBookingServiceGateway {

    public String addRoomsForAvailability(BookingServiceKafkaEvent event);

    public String deleteRoomFromAvailability(BookingServiceKafkaEvent event);

    public String changeAvailabilityStatus(BookingServiceKafkaEvent event);
}
