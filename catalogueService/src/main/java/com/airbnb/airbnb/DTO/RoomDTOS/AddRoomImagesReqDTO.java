package com.airbnb.airbnb.DTO.RoomDTOS;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
public class AddRoomImagesReqDTO {

    @NotNull(message = "room images are required")
    @Size(min = 3, message = "minimum 3 images are required")
    private List<@NotNull @Valid RoomImageReqDTO> roomImagesURL;

    @NotBlank(message = "roomThumbnailImageURL is required")
    private String roomThumbnailImageURL;

    @NotBlank(message = "roomThumbnailImagePublicId is required")
    private String roomThumbnailImagePublicId;
}
