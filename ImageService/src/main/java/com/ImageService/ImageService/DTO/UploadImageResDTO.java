package com.ImageService.ImageService.DTO;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UploadImageResDTO {

    public String imageUrl;

    public String publicId;
}
