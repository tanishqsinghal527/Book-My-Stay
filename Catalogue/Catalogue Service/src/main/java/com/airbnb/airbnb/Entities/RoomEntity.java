package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.query.sql.internal.ParameterRecognizerImpl;

import java.util.List;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "Room")
@Entity

public class RoomEntity extends BaseEntity{

    @Enumerated(EnumType.STRING)
    private RoomTypeEnums roomType;

    private int maxAdults;

    private int maxChildren;

    private int maxInfants;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private String roomDescription;

    private int noOfRooms; //Stock

    private double pricePerNight;

    private boolean isHourlyStayAvailable;

    private double pricePerHour;

    private String roomThumbnailImageURL;

    private String roomThumbnailImagePublicId;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    private List<RoomImageEntity> roomImagesURL;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private VerificationStatusEnums roomVerificationStatus=VerificationStatusEnums.PENDING;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private ActiveStatusEnums activeStatusEnums=ActiveStatusEnums.INACTIVE;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    private List<RoomAmenitiesEntity> roomAmenities;

    @ManyToOne
    @JoinColumn(name = "property_id")
    private PropertyEntity property;

}
