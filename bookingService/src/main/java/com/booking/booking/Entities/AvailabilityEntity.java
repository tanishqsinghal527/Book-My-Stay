package com.booking.booking.Entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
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
@Table(name = "availability")
public class AvailabilityEntity extends BaseEntity{

    private UUID roomId;

    private LocalDate date;

    private int noOfRoomsLeft;

}
