package com.airbnb.airbnb.DTO.PropertyDTOS;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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
    @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Pincode must be of length 6 starting from 1-9 and later 5 digits from 0-9")
    private String pinCode;

    @NotNull(message = "longitude is Required")
    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
    private Double longitude;

    @NotNull(message = "Latitude is Required")
    @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
    private Double latitude;

    @NotBlank(message = "city is Required")
    private String city;
}
