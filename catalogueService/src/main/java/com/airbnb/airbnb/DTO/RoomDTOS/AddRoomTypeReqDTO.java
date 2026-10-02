package com.airbnb.airbnb.DTO.RoomDTOS;

import com.airbnb.airbnb.Enums.RoomTypeEnums;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddRoomTypeReqDTO {

    @NotNull
    private RoomTypeEnums roomType;

}
