package com.booking.booking.Entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "refund_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class RefundEntity extends BaseEntity {

    @Column(nullable = false)
    private UUID bookingId;

    @Column(nullable = false)
    private UUID bookingRoomId;

    @Column(length = 128)
    private String paymentId;

    @Column(nullable = false, unique = true, length = 160)
    private String idempotencyKey;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal refundAmount;

    @Column(nullable = false, length = 32)
    private String status; // PENDING, SUCCEEDED, FAILED

    @Column(length = 128)
    private String providerRefundId;

    @Column(length = 500)
    private String lastError;
}
