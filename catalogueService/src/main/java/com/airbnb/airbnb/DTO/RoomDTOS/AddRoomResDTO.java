package com.airbnb.airbnb.DTO.RoomDTOS;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddRoomResDTO {
    private UUID hostId;
    private UUID propertyId;
    private UUID roomId;
    private String message;
}
