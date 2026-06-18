package com.booking.booking.DTO.ReserveResDTO;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReserveResDTO {

    private UUID bookingId;

    private UUID propertyId;

    private List<ReserveRoomResDTO> rooms;

    private List<PriceDTO> price;

    private double totalGstAmount;

    private double totalAccommodationCost;

    private double convenienceFee;

    private double totalPayableAmount; // convenienceFee + roomTotalAmount of all the rooms


}
