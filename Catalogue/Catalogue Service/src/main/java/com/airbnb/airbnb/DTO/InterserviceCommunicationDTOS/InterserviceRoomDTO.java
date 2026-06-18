package com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS;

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
public class InterserviceRoomDTO {

    private UUID roomId;

    private RoomTypeEnums roomType;

    private int maxAdults;

    private int maxChildren;

    private int maxInfants;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private String roomDescription;

    private int noOfRooms;

    private double pricePerNight;

    private boolean isHourlyStayAvailable;

    private double pricePerHour;

    private String roomThumbnailImageURL;

    private List<String> roomImagesURL;

    private VerificationStatusEnums roomVerificationStatus;

    private ActiveStatusEnums activeStatusEnums;

    private List<InterserviceAmenityDTO> roomAmenities;
}
