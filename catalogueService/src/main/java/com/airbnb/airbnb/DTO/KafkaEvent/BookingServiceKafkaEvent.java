package com.airbnb.airbnb.DTO.KafkaEvent;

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
public class BookingServiceKafkaEvent {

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
