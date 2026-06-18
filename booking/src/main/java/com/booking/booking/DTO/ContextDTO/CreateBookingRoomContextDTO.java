package com.booking.booking.DTO.ContextDTO;

import com.booking.booking.Enums.RoomTypeEnums;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateBookingRoomContextDTO {

    private UUID bookingId;

    private String propertyName;
    private String propertyThumbnailImage;

    private String city;
    private String state;

    private UUID roomId;
    private RoomTypeEnums roomType;
    private String roomThumbnailImage;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;

    private String guestName;
    private String guestContactNumber;
    private String guestEmailId;

    private int noOfRooms;
    private int noOfInfants;
    private int noOfAdults;
    private int noOfChildren;

    private double pricePerNight;
    private double gst;

}
