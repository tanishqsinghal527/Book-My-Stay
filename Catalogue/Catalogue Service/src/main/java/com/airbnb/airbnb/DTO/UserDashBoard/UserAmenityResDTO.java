package com.airbnb.airbnb.DTO.UserDashBoard;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserAmenityResDTO {
    private UUID amenityId;

    private String amenityName;
}
