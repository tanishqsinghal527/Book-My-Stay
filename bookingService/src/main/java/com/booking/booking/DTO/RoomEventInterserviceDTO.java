package com.booking.booking.DTO;

import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RoomEventInterserviceDTO {

    private UUID propertyId;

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

    private String roomThumbnailImageURL;

    private ActiveStatusEnums roomActiveStatus;

    private VerificationStatusEnums roomVerificationStatus;

    private UUID eventId;

    private Long roomVersion;

}
