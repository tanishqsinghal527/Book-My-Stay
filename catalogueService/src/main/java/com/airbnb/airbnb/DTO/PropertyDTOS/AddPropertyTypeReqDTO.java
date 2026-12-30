package com.airbnb.airbnb.DTO.PropertyDTOS;

import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;



@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddPropertyTypeReqDTO {

    @NotNull(message = "PropertyType is required")
    private PropertyTypeEnums propertyType;
}
