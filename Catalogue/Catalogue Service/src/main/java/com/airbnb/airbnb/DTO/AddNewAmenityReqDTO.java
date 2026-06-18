package com.airbnb.airbnb.DTO;

import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AddNewAmenityReqDTO {

    private String  amenityName;
    private AmenityTypeEnums amenityType;
}
