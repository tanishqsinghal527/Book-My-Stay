package com.booking.booking.Entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_attempts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class PaymentAttemptEntity extends BaseEntity {

    @Column(nullable = false)
    private UUID bookingId;

    @Column(nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @Column(unique = true, length = 128)
    private String razorpayOrderId;

    @Column(length = 128)
    private String razorpayPaymentId;

    @Column(nullable = false)
    private long amountInPaise;

    @Column(nullable = false, length = 8)
    private String currency;

    @Column(nullable = false, length = 40)
    private String status; // CREATING, CREATED, PAID, FAILED, REQUIRES_RECONCILIATION

    @Column(name = "claim_token")
    private UUID claimToken;

    @Column(name = "locked_at")
    private Instant lockedAt;

    @Column(length = 500)
    private String lastError;
}
