package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.persistence.Column;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddRoomPriceReqDTO {

    @Positive
    private double pricePerNight;


    private Boolean hourlyStayAvailable;

    private double pricePerHour;


}
