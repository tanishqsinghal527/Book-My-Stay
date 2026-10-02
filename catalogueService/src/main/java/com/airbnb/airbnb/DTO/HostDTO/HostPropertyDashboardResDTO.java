package com.airbnb.airbnb.DTO.HostDTO;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HostPropertyDashboardResDTO {
    private UUID propertyId;

    private String propertyName;

    private String propertyDescription;

    private PropertyTypeEnums propertyType;

    private String licenceNum;

    private VerificationStatusEnums propertyVerificationStatus;

    private String thumbnailImageURL;

    private double avgRating;

    private String state;

    private ActiveStatusEnums propertyStatus;

    private RegistrationStatusEnums propertyRegistrationStatus;
}
