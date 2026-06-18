package com.booking.booking.Services.BookingService;

import com.booking.booking.Enums.BookingStepEnum;
import com.booking.booking.Services.BookingService.BookingSteps.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;

@Configuration
public class Config {

    @Bean
    public HashMap<BookingStepEnum,IStep> stepMap(CheckAvailabilityAndReserveStep checkAvailabilityAndReserveStep,
                                                  CreateBooking createBooking,
                                                  CreateBookingRoomStep createBookingRoomStep,
                                                  CancelBookingReservation cancelBookingReservation){
        HashMap<BookingStepEnum,IStep> map=new HashMap<>();
        map.put(BookingStepEnum.CheckAvailabilityAndReserveStep,checkAvailabilityAndReserveStep);
        map.put(BookingStepEnum.CreateBooking,createBooking);
        map.put(BookingStepEnum.CreateBookingRoomStep,createBookingRoomStep);
        map.put(BookingStepEnum.CancelBookingReservation,cancelBookingReservation);
        return map;
    }
}
