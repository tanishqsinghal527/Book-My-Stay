package com.booking.booking.Entities;


import com.booking.booking.Enums.BookingStatusEnums;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Entity
@Table(name = "Booking")
public class BookingEntity extends BaseEntity{

    private UUID guestId;

    private UUID hostId;

    private UUID propertyId;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BookingStatusEnums bookingStatus=BookingStatusEnums.RESERVED;

    private int totalNoOfRooms;

    private double totalPayableAmount;

    private double convenienceFee;

    private String razorPayOrderId;

    private String razorPayPaymentId;
}
