package com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ValidateImageReqDTO {

    private String imageUrl;

    private String publicId;

    private String uploadId;

    private String uploadType;
}
