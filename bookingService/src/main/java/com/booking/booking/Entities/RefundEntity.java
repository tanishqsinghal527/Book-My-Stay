package com.booking.booking.Entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;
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
    private String status; // PENDING, PROCESSING, PROVIDER_PENDING, SUCCEEDED, FAILED, RECONCILIATION_REQUIRED

    @Column(length = 128)
    private String providerRefundId;

    @Column(name = "claim_token")
    private UUID claimToken;

    @Column(name = "locked_at")
    private Instant lockedAt;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Builder.Default
    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Builder.Default
    @Column(name = "max_retries", nullable = false)
    private int maxRetries = 5;

    @Column(length = 500)
    private String lastError;
}
