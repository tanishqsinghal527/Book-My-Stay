package com.booking.booking.DTO.ReserveResDTO;

import com.booking.booking.Enums.RoomTypeEnums;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PriceDTO {

    private UUID roomId;

    private RoomTypeEnums roomType;

    private int noOfRooms;

    private long totalNights;

    private double pricePerNight;

    private double accommodationCost; // pricePerNight* totalNights * noOfRooms

    private double gstPercentage;

    private double gstAmount;

    private double roomTotalAmount; // gstAmount + accommodationCost
}
