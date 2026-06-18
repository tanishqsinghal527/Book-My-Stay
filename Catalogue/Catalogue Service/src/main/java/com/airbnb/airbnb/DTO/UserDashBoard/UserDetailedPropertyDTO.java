package com.airbnb.airbnb.DTO.UserDashBoard;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import lombok.*;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDetailedPropertyDTO {

    private UUID propertyId;

    private String hostName;

    private PropertyTypeEnums propertyType;

    private String propertyName;

    private String propertyDescription;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    private VerificationStatusEnums propertyVerificationStatus;

    private List<String> propertyImagesURL;

    private double avgRating;

    private List<String> propertyAmenities;

    private List<UserRoomDTO> rooms;

    private UserAddressResDTO address;

    private ActiveStatusEnums propertyStatus;

}
