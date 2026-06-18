package com.airbnb.airbnb.DTO.UserDashBoard;

import jakarta.persistence.Column;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserAddressResDTO {
    private String address;

    private String landmark;

    private String state;

    private String pinCode;

    private double longitude;

    private double latitude;

    private String city;
}
