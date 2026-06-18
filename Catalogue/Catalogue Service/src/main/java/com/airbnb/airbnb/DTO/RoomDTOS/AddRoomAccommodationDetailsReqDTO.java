package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.persistence.Column;
import jakarta.validation.constraints.Positive;
import lombok.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddRoomAccommodationDetailsReqDTO {

    @Positive
    private int maxAdults;


    @Positive
    private int maxChildren;

    @Positive
    private int maxInfants;
}
