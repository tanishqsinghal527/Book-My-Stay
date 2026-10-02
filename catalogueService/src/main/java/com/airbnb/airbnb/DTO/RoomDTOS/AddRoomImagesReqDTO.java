package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
public class AddRoomImagesReqDTO {

    @Size(min = 3,message = "minimum 3 images are required")
    private List<RoomImageReqDTO> roomImagesURL;

    @NotBlank
    private String roomThumbnailImageURL;

    private String roomThumbnailImagePublicId;

}
