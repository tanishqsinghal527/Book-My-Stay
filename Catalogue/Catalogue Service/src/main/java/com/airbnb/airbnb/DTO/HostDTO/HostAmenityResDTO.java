package com.airbnb.airbnb.DTO.HostDTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HostAmenityResDTO {
    private UUID amenityId;
    private String amenityName;
}
