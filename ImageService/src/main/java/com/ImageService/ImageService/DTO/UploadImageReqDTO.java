package com.ImageService.ImageService.DTO;

import com.ImageService.ImageService.Enums.UploadTypeEnum;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UploadImageReqDTO {

    private String uploadId;  // can be roomId / propertyId

    private MultipartFile multipartFile;

    private UploadTypeEnum uploadType; //PROPERTY / ROOM
}
