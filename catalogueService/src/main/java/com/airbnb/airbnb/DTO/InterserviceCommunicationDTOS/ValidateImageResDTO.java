package com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS;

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
