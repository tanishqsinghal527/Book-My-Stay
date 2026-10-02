package com.booking.booking.DTO.ContextDTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateBookingContextDTO {

    private UUID userId;

    private UUID hostId;

    private UUID propertyId;

    private int totalNoOfRooms;

    private double totalPrice;

    private double convenienceFee;

}
