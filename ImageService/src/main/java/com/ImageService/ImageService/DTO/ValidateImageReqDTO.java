package com.ImageService.ImageService.DTO;

import com.ImageService.ImageService.Enums.UploadTypeEnum;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ValidateImageReqDTO {

    private String imageUrl;

    private String publicId;

    private String uploadId;

    private UploadTypeEnum uploadType;
}
