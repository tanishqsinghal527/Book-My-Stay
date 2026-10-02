package com.airbnb.airbnb.DTO.RedisDTOS;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RedisAddressDTO {
    private String address;

    private String landmark;

    private String state;

    private String pinCode;

    private double longitude;

    private double latitude;

    private String city;
}
