package com.booking.booking.Entities;


import com.booking.booking.Enums.BookingStatusEnums;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
@Entity
@Table(name = "Booking", uniqueConstraints = {
        @UniqueConstraint(name = "uk_booking_guest_idempotency", columnNames = {"guest_id", "idempotency_key"})
})
public class BookingEntity extends BaseEntity{

    @Column(name = "guest_id")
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

    @Column(name = "reserved_until")
    private Instant reservedUntil;

    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    @Column(name = "request_fingerprint", length = 64)
    private String requestFingerprint;
}
