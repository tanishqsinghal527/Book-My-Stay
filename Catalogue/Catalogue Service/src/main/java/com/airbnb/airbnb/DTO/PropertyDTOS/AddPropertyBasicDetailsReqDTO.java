package com.airbnb.airbnb.DTO.PropertyDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddPropertyBasicDetailsReqDTO {

    @NotNull
    @NotBlank(message = "Property Name is required")
    @Size(min = 5 , max = 100)
    private String propertyName;

    @NotBlank(message = "description is Required")
    @NotNull
    private String propertyDescription;

    @NotNull
    @NotBlank(message = "LicenceNum is required")
    private String licenceNum;

    @NotNull(message = "Expiry Date is required")
    private LocalDate licenceExpiryDate;

    @NotNull(message = "checkInTime is required")
    private LocalTime checkInTime;

    @NotNull(message = "checkOutTime is required")
    private LocalTime checkOutTime;


}
