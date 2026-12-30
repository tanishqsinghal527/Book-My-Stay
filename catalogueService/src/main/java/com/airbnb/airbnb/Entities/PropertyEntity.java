package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "property")
@Entity

public class PropertyEntity extends BaseEntity {
    @Column(nullable = false)
    private UUID hostId;

    @Enumerated(EnumType.STRING)
    private PropertyTypeEnums propertyType;

    private String propertyName;

    private String licenceNum;

    private LocalDate licenceExpiryDate;

    private String propertyDescription;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerificationStatusEnums propertyVerificationStatus=VerificationStatusEnums.PENDING;

    @OneToMany(mappedBy = "property",cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    private List<PropertyImageEntity> propertyImagesURL;

    private String thumbnailImageURL;

    private String thumbnailImagePublicId;

    private String licenceImageUrl;

    private String licenceImagePublicId;

    private double avgRating;

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    private List<PropertyAmenitiesEntity> propertyAmenities;

    //  mapping with room Entity
    @OneToMany(mappedBy = "property",cascade = CascadeType.ALL,fetch = FetchType.EAGER)
    private List<RoomEntity> rooms;

    //  Owner Side
    @OneToOne(cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    @JoinColumn(name = "addressId")
    private AddressEntity address;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private ActiveStatusEnums propertyStatus= ActiveStatusEnums.INACTIVE;

    @Builder.Default
    @Column(name = "data_version", nullable = false)
    private Long dataVersion = 0L;

    @PreUpdate
    public void bumpVersion() {
        this.dataVersion = (this.dataVersion == null ? 0L : this.dataVersion) + 1L;
    }

    }

