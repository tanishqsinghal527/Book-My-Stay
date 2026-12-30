package com.booking.booking.Repositories;

import com.booking.booking.Entities.RefundEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefundRepository extends JpaRepository<RefundEntity, UUID> {
    Optional<RefundEntity> findByIdempotencyKey(String idempotencyKey);
    List<RefundEntity> findByStatusOrderByCreatedAtAsc(String status, Pageable pageable);

    @Query("SELECT r.id FROM RefundEntity r WHERE " +
            "(r.status IN ('PENDING', 'PROVIDER_PENDING') AND (r.nextAttemptAt IS NULL OR r.nextAttemptAt <= :now)) " +
            "OR (r.status = 'PROCESSING' AND r.lockedAt < :staleBefore) " +
            "ORDER BY COALESCE(r.nextAttemptAt, r.createdAt) ASC, r.id ASC")
    List<UUID> findClaimableRefundIds(@Param("now") Instant now, @Param("staleBefore") Instant staleBefore, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RefundEntity r SET r.status = 'PROCESSING', r.claimToken = :claimToken, r.lockedAt = :now " +
            "WHERE r.id = :id AND (" +
            "(r.status IN ('PENDING', 'PROVIDER_PENDING') AND (r.nextAttemptAt IS NULL OR r.nextAttemptAt <= :now)) " +
            "OR (r.status = 'PROCESSING' AND r.lockedAt < :staleBefore))")
    int claimRefund(@Param("id") UUID id,
                    @Param("claimToken") UUID claimToken,
                    @Param("now") Instant now,
                    @Param("staleBefore") Instant staleBefore);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE RefundEntity r SET r.status = :status, r.providerRefundId = :providerRefundId, " +
            "r.lastError = :lastError, r.nextAttemptAt = :nextAttemptAt, r.retryCount = :retryCount, " +
            "r.claimToken = null, r.lockedAt = null " +
            "WHERE r.id = :id AND r.claimToken = :claimToken AND r.status = 'PROCESSING'")
    int markOutcomeIfClaimMatches(@Param("id") UUID id,
                                  @Param("claimToken") UUID claimToken,
                                  @Param("status") String status,
                                  @Param("providerRefundId") String providerRefundId,
                                  @Param("lastError") String lastError,
                                  @Param("nextAttemptAt") Instant nextAttemptAt,
                                  @Param("retryCount") int retryCount);

    @Query("SELECT COALESCE(SUM(r.refundAmount), 0) FROM RefundEntity r WHERE r.bookingId = :bookingId AND r.status NOT IN ('FAILED')")
    BigDecimal sumActiveRefundsForBooking(@Param("bookingId") UUID bookingId);
}
