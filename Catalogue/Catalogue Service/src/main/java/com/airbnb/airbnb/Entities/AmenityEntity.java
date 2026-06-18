package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Set;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Table(name = "Amenity")
public class AmenityEntity extends BaseEntity {

    @Column(nullable = false)
    private String amenityName;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private AmenityTypeEnums amenityType;

    @OneToMany(mappedBy = "amenity", cascade = CascadeType.ALL)
    private List<PropertyAmenitiesEntity> propertyAmenities;

    @OneToMany(mappedBy = "amenity", cascade = CascadeType.ALL)
    private List<RoomAmenitiesEntity> roomAmenities;
}


