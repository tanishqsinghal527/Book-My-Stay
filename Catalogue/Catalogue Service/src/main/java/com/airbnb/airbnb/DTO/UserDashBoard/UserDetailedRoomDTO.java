package com.airbnb.airbnb.DTO.UserDashBoard;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDetailedRoomDTO {

    private UUID roomId;

    private RoomTypeEnums roomType;

    private int maxAdults;

    private int maxChildren;

    private int maxInfants;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private String roomDescription;

    private double pricePerNight;

    private boolean isHourlyStayAvailable;

    private double pricePerHour;

    private List<String> roomImagesURL;

    private VerificationStatusEnums roomVerificationStatus;

    private List<String> roomAmenities;

    private ActiveStatusEnums activeStatusEnums;

}
