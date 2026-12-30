package com.airbnb.airbnb.DTO.HostDTO;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HostRoomDetailedDashboardResDTO {
    private UUID roomId;

    private RoomTypeEnums roomType;

    private int maxAdults;

    private int maxChildren;

    private int maxInfants;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private String roomDescription;

    private int noOfRooms; //Stock

    private Integer confirmedStock;

    private Integer requestedStock;

    private String stockSyncStatus;

    private String lastStockError;

    private double pricePerNight;

    private String roomThumbnailImage;

    private List<String> roomImagesURL;

    private VerificationStatusEnums roomVerificationStatus;

    private ActiveStatusEnums activeStatusEnums;

    private List<HostAmenityResDTO> roomAmenities;

}
