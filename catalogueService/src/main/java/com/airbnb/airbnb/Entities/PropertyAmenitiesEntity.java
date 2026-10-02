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

import java.util.UUID;

@Getter
@Entity
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Table(name = "PropertyAmenities")
public class PropertyAmenitiesEntity extends BaseEntity{

    @ManyToOne
    @JoinColumn(name = "PropertyId")
    private PropertyEntity property;


    @ManyToOne
    @JoinColumn(name = "amenity_id")
    private AmenityEntity amenity;


}
