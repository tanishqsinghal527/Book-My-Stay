package com.booking.booking.DTO;

import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PriceCalculationResDTO {

    List<PriceDTO> priceDetails;

    private double totalAccommodationCost;

    private double convenienceFee;

    private double totalGstAmount;

    private double totalPayableAmount; // convenienceFee + roomTotalAmount of all the rooms

}
