package com.booking.booking.DTO;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RoomPriceCalculationReqDTO {

    private UUID roomId;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private int noOfRooms;

    private int noOfInfants;

    private int noOfAdults;

    private int noOfChildren;

}
