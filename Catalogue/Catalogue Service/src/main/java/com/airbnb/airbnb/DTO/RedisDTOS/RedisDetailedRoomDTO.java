package com.airbnb.airbnb.DTO.RedisDTOS;

import com.airbnb.airbnb.DTO.HostDTO.HostAmenityResDTO;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RedisDetailedRoomDTO {

    private UUID roomId;

    private RoomTypeEnums roomType;

    private int maxAdults;

    private int maxChildren;

    private int maxInfants;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private String roomDescription;

    private int noOfRooms; //Stock

    private double pricePerNight;

    private boolean hourlyStayAvailable;

    private double pricePerHour;

    private String roomThumbnailImage;

    private List<String> roomImagesURL;

    private VerificationStatusEnums roomVerificationStatus;

    private List<RedisAmenityDTO> roomAmenities;

    private ActiveStatusEnums activeStatusEnums;
}
