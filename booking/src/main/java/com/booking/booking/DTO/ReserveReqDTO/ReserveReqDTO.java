package com.booking.booking.DTO.ReserveReqDTO;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReserveReqDTO {

    private UUID hostId;

    private UUID propertyId;

    private List<ReserveRoomReqDTO> rooms;
}
