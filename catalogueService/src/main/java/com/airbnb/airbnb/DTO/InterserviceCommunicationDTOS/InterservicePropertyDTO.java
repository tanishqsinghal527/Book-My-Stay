package com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InterservicePropertyDTO {

    private UUID propertyId;

    private UUID hostId;

    private PropertyTypeEnums propertyType;

    private String propertyName;

    private String licenceNum;

    private LocalDate licenceExpiryDate;

    private String propertyDescription;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    private VerificationStatusEnums propertyVerificationStatus;

    private List<String> propertyImagesURL;

    private String thumbnailImageURL;

    private String licenceImageUrl;

    private double avgRating;

    private List<InterserviceAmenityDTO> propertyAmenities;

    private List<InterserviceRoomDTO> rooms;

    private InterserviceAddressDTO address;

    private ActiveStatusEnums propertyStatus;

}