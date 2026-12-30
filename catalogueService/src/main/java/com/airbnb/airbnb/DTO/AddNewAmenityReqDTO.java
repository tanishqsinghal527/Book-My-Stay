package com.airbnb.airbnb.DTO;

import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AddNewAmenityReqDTO {

    @NotBlank(message = "amenityName is required")
    private String amenityName;

    @NotNull(message = "amenityType is required")
    private AmenityTypeEnums amenityType;
}
