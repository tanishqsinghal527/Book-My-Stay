package com.booking.booking.DTO.ReadDTO;

import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Enums.StayStatusEnums;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BookingReadDTO {

    private UUID bookingId;
    private UUID roomId;

    private String propertyName;
    private String state;
    private String city;

    private String roomThumbnailImage;
    private RoomTypeEnums roomType;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;

    private int noOfRooms;
    private int noOfInfants;
    private int noOfAdults;
    private int noOfChildren;

    private long totalNights;
    private double pricePerNight;
    private double totalAccommodationAmount;
    private double gstPercentage;
    private double gstAmount;
    private double totalPrice; // gst + totalAccommodationAmount

    private StayStatusEnums stayStatus;

    private String guestName;
    private String guestContactNumber;
    private String guestEmailId;

}
