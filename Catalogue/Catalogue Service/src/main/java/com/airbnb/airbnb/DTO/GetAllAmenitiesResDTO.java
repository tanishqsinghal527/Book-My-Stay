package com.airbnb.airbnb.DTO;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GetAllAmenitiesResDTO {

    private List<AmenityResDTO> amenities;

}
