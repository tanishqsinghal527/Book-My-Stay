package com.airbnb.airbnb.DTO.PropertyDTOS;

import jakarta.validation.Valid;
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

    @NotNull(message = "Property Image is Required")
    @Size(min = 3)
    private List<@NotNull @Valid PropertyImageReqDTO> propertyImageReqDTOS;

    @NotBlank(message = "thumbnailImageURL is Required")
    private String thumbnailImageURL;

    @NotBlank(message = "thumbnailImagePublicId is Required")
    private String thumbnailImagePublicId;

    @NotBlank(message = "LicenceImageURL is Required")
    private String LicenceImageURL;

    @NotBlank(message = "LicenceImagePublicId is Required")
    private String LicenceImagePublicId;
}
