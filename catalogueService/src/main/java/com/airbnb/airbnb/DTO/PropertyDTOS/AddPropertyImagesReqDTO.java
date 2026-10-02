package com.airbnb.airbnb.DTO.PropertyDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddPropertyImagesReqDTO {

    @NotNull( message = "Property Image is Required")
    @Size(min = 3)
    private List<PropertyImageReqDTO> propertyImageReqDTOS;


    @NotBlank( message = "Property Image is Required")
    private String thumbnailImageURL;

    private String thumbnailImagePublicId;

    @NotBlank
    private String LicenceImageURL;

    private String LicenceImagePublicId;
}
