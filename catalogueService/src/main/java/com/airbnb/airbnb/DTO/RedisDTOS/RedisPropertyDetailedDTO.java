package com.airbnb.airbnb.DTO.RedisDTOS;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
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
public class RedisPropertyDetailedDTO {

    private UUID propertyId;

    private UUID hostId;

    private Long dataVersion;

    private PropertyTypeEnums propertyType;

    private String propertyName;

    private String licenceNum;

    private LocalDate licenceExpiryDate;

    private String propertyDescription;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    private VerificationStatusEnums propertyVerificationStatus;

    private List<String> propertyImagesURL;

    private String propertyThumbnailImageURL;

    private String licenceImageUrl;

    private double avgRating;

    private ActiveStatusEnums propertyStatus;

    private List<RedisAmenityDTO> propertyAmenities;

    private List<RedisDetailedRoomDTO> rooms;

    private RedisAddressDTO address;

}
