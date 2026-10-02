package com.ImageService.ImageService.DTO;

import com.ImageService.ImageService.Enums.UploadTypeEnum;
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
