package com.airbnb.airbnb.DTO.HostDTO;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HostPropertyAddressResDTO {

    private String address;

    private String landmark;

    private String state;

    private String pinCode;

    private double longitude;

    private double latitude;

    private String city;
}
