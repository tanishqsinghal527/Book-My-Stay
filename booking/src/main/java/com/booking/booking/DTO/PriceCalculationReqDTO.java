package com.booking.booking.DTO;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PriceCalculationReqDTO {

    private UUID propertyId;

    List<RoomPriceCalculationReqDTO> rooms;

}
