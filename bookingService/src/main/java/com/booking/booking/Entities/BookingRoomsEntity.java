package com.booking.booking.Entities;

import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Enums.StayStatusEnums;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Entity
@Table(name = "BookingRooms")
public class BookingRoomsEntity extends BaseEntity{

    private UUID bookingId;

    private String propertyName;
    private String propertyThumbnailImage;

    private String city;
    private String state;

    private UUID roomId;

    @Enumerated(EnumType.STRING)
    private RoomTypeEnums roomType;
    private String roomThumbnailImage;

    private String guestName;
    private String guestContactNumber;
    private String guestEmailId;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;

    private LocalTime checkInTime;
    private LocalTime checkOutTime;

    private int noOfRooms;
    private int noOfAdults;
    private int noOfChildren;
    private int noOfInfants;

    private double pricePerNight;
    private double gst;

    @jakarta.persistence.Column(name = "line_accommodation_amount", precision = 14, scale = 2)
    private java.math.BigDecimal lineAccommodationAmount;

    @jakarta.persistence.Column(name = "line_gst_amount", precision = 14, scale = 2)
    private java.math.BigDecimal lineGstAmount;

    @jakarta.persistence.Column(name = "line_total_amount", precision = 14, scale = 2)
    private java.math.BigDecimal lineTotalAmount;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private StayStatusEnums stayStatus=StayStatusEnums.RESERVED;

}
