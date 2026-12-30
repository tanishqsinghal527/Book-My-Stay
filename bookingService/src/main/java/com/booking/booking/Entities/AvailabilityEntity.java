package com.booking.booking.Entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Entity
@Table(name = "availability", uniqueConstraints = {
        @UniqueConstraint(name = "uk_availability_room_date", columnNames = {"room_id", "date"})
})
public class AvailabilityEntity extends BaseEntity{

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private int noOfRoomsLeft;

}
