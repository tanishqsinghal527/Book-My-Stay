package com.airbnb.airbnb.DTO.HostDTO;

import com.airbnb.airbnb.Enums.*;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HostRoomDashboardResDTO {

    private UUID roomId;

    private String roomThumbnailImage;

    private RoomTypeEnums roomType;

    private String roomDescription;

    private VerificationStatusEnums roomVerificationStatus;

    private double pricePerNight;

    private double pricePerHour;

    private RegistrationStepStatusEnums registrationStepStatusEnums;

    private ActiveStatusEnums activeStatusEnums;

    private RegistrationStatusEnums roomRegistrationStatus;

}
