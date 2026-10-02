package com.airbnb.airbnb.DTO.PropertyDTOS;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PropertyImageReqDTO {
    private String imageUrl;

    private String publicId;
}
