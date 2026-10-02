package com.airbnb.airbnb.DTO.UserDashBoard;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserRoomDTO {

    private UUID roomId;

    private RoomTypeEnums roomType;

    // maxAdults + maxChildren
    private int guests;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private double pricePerNight;

    private boolean isHourlyStayAvailable;

    private double pricePerHour;

    private String roomThumbnailImageURL;

    private VerificationStatusEnums roomVerificationStatus;

    private ActiveStatusEnums activeStatusEnums;

}
