package com.booking.booking.DTO;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddressResDTO {

    private String address;

    private String landmark;

    private String state;

    private String pinCode;

    private double longitude;

    private double latitude;

    private String city;
}
