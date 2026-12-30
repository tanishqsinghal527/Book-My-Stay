package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RoomTypeEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "Room", uniqueConstraints = {
        @UniqueConstraint(name = "uk_room_property_type", columnNames = {"property_id", "room_type"})
})
@Entity

public class RoomEntity extends BaseEntity{

    @Enumerated(EnumType.STRING)
    private RoomTypeEnums roomType;

    private int maxAdults;

    private int maxChildren;

    private int maxInfants;

    private int noOfBedrooms;

    private int noOfBathrooms;

    private String roomDescription;

    private int noOfRooms; //Stock

    private double pricePerNight;

    private String roomThumbnailImageURL;

    private String roomThumbnailImagePublicId;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    private List<RoomImageEntity> roomImagesURL;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private VerificationStatusEnums roomVerificationStatus=VerificationStatusEnums.PENDING;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    private ActiveStatusEnums activeStatusEnums=ActiveStatusEnums.INACTIVE;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL,fetch = FetchType.EAGER,orphanRemoval = true)
    private List<RoomAmenitiesEntity> roomAmenities;

    @ManyToOne
    @JoinColumn(name = "property_id")
    private PropertyEntity property;

    @Builder.Default
    @Column(name = "room_version", nullable = false)
    private Long roomVersion = 0L;

    @Column(name = "confirmed_stock")
    private Integer confirmedStock;

    @Column(name = "requested_stock")
    private Integer requestedStock;

    @Column(name = "pending_stock_version")
    private Long pendingStockVersion;

    @Column(name = "confirmed_stock_version")
    private Long confirmedStockVersion;

    @Builder.Default
    @Column(name = "stock_sync_status", nullable = false, length = 32)
    private String stockSyncStatus = "SYNCED";

    @Column(name = "last_stock_error", length = 500)
    private String lastStockError;

    public long nextRoomVersion() {
        long next = (this.roomVersion == null ? 0L : this.roomVersion) + 1L;
        this.roomVersion = next;
        return next;
    }

}
