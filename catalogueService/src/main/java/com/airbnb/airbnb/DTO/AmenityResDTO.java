package com.airbnb.airbnb.DTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AmenityResDTO {

    private UUID amenityId;

    private String amenityName;

}
