package com.booking.booking.Entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "room_inventory_tombstones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomInventoryTombstoneEntity {

    @Id
    private UUID roomId;

    @Column(nullable = false)
    private long lastVersion;

    @Builder.Default
    @Column(nullable = false)
    private boolean deleted = true;

    @Column
    private Instant deletedAt;
}
