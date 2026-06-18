package com.airbnb.airbnb.DTO;

import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SearchPropertyDTO {
    private PropertyTypeEnums propertyType;

    private String state;

    private String city;

    private Double maxPricePerNight;

    private String searchTerm;

    private int pageNumber;

}
