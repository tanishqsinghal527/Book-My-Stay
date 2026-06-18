package com.booking.booking.DTO.ReserveResDTO;

import com.booking.booking.Enums.RoomTypeEnums;
import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReserveRoomResDTO {

    private UUID roomId;

    private RoomTypeEnums roomType;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private int noOfRooms;

    private int noOfInfants;

    private int noOfAdults;

    private int noOfChildren;

    private String guestName;

    private String guestContactNumber;

    private String guestEmail;

}
