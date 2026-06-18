package com.airbnb.airbnb.DTO.RedisDTOS;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RedisAmenityDTO {
    private UUID amenityId;
    private String amenityName;
}
