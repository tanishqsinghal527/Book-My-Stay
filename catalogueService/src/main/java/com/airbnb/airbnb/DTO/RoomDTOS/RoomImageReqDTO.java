package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RoomImageReqDTO {

    @NotBlank(message = "imageUrl is required")
    private String imageUrl;

    @NotBlank(message = "publicId is required")
    private String publicId;
}
