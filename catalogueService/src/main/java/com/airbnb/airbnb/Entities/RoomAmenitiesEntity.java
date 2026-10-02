package com.airbnb.airbnb.Entities;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Table(name = "RoomAmenities")
public class RoomAmenitiesEntity extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "RoomId")
    private RoomEntity room;

    @ManyToOne
    @JoinColumn(name = "amenity_id")
    private AmenityEntity amenity;
}
