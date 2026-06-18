package com.airbnb.airbnb.DTO.RoomDTOS;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RoomImageReqDTO {

    private String imageUrl;

    private String publicId;
}
