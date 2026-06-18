package com.airbnb.airbnb.DTO.PropertyDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddAddressReqDTO {

    @NotBlank(message = "address is Required")
    private String address;

    @NotBlank(message = "landmark is Required")
    private String landmark;

    @NotBlank(message = "state is Required")
    private String state;

    @NotNull(message = "pincode is Required")
    @Pattern(regexp = "^[1-9][0-9]{5}$",message = "Pincode must be of length 6 starting from 1-9 and later 5 digits from 0-9")
    private String pinCode;

    @NotNull(message = "longitude is Required")
    private double longitude;

    @NotNull(message = "Latitude is Required")
    private double latitude;

    @NotNull(message = "city is Required")
    private String city;
}
