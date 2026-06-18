package com.airbnb.airbnb.DTO.PropertyDTOS.ResDTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddPropertyResDTO {

    private UUID hostId;
    private UUID propertyId;
}
