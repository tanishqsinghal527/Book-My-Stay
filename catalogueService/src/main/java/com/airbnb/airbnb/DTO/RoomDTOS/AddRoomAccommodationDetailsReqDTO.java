package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddRoomAccommodationDetailsReqDTO {

    @Positive
    private int maxAdults;

    @PositiveOrZero
    private int maxChildren;

    @PositiveOrZero
    private int maxInfants;
}
