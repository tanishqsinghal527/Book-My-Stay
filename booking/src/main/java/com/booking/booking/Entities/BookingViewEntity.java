package com.booking.booking.Entities;

import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Enums.StayStatusEnums;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
@NoArgsConstructor
@Immutable
@Entity
@Table(name = "BookingView")
public class BookingViewEntity {

    @Id
    private UUID id;

    private UUID bookingId;
    private UUID bookingRoomId;

    private UUID userId;
    private UUID hostId;
    private UUID propertyId;
    private UUID roomId;

    private StayStatusEnums stayStatus;

    private String propertyName;
    private String state;
    private String city;

    private String roomThumbnailImage;
    private RoomTypeEnums roomType;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;

    private int noOfRooms;
    private int noOfInfants;
    private int noOfAdults;
    private int noOfChildren;

    private String guestName;
    private String guestContactNumber;
    private String guestEmailId;

    private double pricePerNight;
    private double gstPercentage;
    private double convenienceFee;

}
