package com.booking.booking.DTO;


import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.PropertyTypeEnums;
import com.booking.booking.Enums.VerificationStatusEnums;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Builder
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PropertyResDTO {
    private UUID hostId;

    private UUID propertyId;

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

    private List<AmenityResDTO> propertyAmenities;

    private List<RoomResDTO> rooms;

    private AddressResDTO address;

    private ActiveStatusEnums propertyStatus;

}
