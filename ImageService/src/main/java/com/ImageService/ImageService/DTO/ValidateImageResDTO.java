package com.ImageService.ImageService.DTO;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ValidateImageResDTO {

    private  boolean isExist;

    private String message;

}
