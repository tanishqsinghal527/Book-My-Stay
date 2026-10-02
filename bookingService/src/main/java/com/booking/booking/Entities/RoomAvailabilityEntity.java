package com.booking.booking.Entities;

import com.booking.booking.Enums.ActiveStatusEnums;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Setter
@Getter
@Table(name = "AvailableRooms")
public class RoomAvailabilityEntity extends BaseEntity{

    private UUID roomId;

    private int totalNoOfRooms;

    @Enumerated(EnumType.STRING)
    private ActiveStatusEnums activeStatus;
}
