package com.booking.booking.DTO;

import lombok.*;

import java.util.UUID;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class AmenityResDTO {

    private UUID amenityId;

    private String amenityName;
}
