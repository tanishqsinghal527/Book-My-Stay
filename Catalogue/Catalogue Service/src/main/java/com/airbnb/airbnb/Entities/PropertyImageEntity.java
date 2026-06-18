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

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "propertyImages")
@Entity
public class PropertyImageEntity extends BaseEntity{

    private String propertyImageUrl;

    private String publicId;

    @ManyToOne
    @JoinColumn(name = "propertyImagesURL")
    private PropertyEntity property;
}
