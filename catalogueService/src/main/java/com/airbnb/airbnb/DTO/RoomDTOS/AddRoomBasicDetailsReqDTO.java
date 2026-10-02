package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddRoomBasicDetailsReqDTO {

    @NotNull
    @NotBlank(message = "Desc is required")
    private  String roomDescription;

    @Positive
    private int noOfRooms;

    @Positive
    private int noOfBedrooms;

    @Positive
    private int noOfBathrooms;
}
