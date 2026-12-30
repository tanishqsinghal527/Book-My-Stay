package com.booking.booking.Entities;

import com.booking.booking.Enums.ActiveStatusEnums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Setter
@Getter
@Table(name = "AvailableRooms", uniqueConstraints = {
        @UniqueConstraint(name = "uk_available_rooms_room_id", columnNames = "room_id")
})
public class RoomAvailabilityEntity extends BaseEntity{

    @Column(name = "room_id", nullable = false, unique = true)
    private UUID roomId;

    private int totalNoOfRooms;

    @Enumerated(EnumType.STRING)
    private ActiveStatusEnums activeStatus;

    @Builder.Default
    @Column(name = "last_applied_version", nullable = false)
    private long lastAppliedVersion = 0L;
}
