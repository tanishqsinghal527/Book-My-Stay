package com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InterserviceAmenityDTO {

    private UUID amenityId;

    private String amenityName;
}
