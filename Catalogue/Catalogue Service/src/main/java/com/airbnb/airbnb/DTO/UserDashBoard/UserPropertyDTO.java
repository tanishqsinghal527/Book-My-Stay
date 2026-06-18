package com.airbnb.airbnb.DTO.UserDashBoard;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserPropertyDTO {

    private UUID propertyId;

    private PropertyTypeEnums propertyType;

    private String propertyName;

    private VerificationStatusEnums propertyVerificationStatus;

    private String thumbnailImageURL;

    private double avgRating;

    private String state;

    private String city;

    private double pricePerNight;

    private double pricePerHour;

    private ActiveStatusEnums propertyStatus;
}

