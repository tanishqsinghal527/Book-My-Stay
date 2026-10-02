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
@Table(name = "roomImages")
@Entity

public class RoomImageEntity extends BaseEntity{

    private String roomImageUrl;

    private String publicId;

    @ManyToOne
    @JoinColumn(name = "roomImagesUrl")
    private RoomEntity room;

}
