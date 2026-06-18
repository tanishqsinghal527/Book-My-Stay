package com.ImageService.ImageService.DTO;

import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ValidateImageReqDTO {

    private String imageUrl;

    private String publicId;
}
