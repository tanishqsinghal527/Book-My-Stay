package com.booking.booking.Repositories;

import com.booking.booking.Entities.RefundEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefundRepository extends JpaRepository<RefundEntity, UUID> {
    Optional<RefundEntity> findByIdempotencyKey(String idempotencyKey);
    List<RefundEntity> findByStatusOrderByCreatedAtAsc(String status, Pageable pageable);

    @Query("SELECT COALESCE(SUM(r.refundAmount), 0) FROM RefundEntity r WHERE r.bookingId = :bookingId AND r.status <> 'FAILED'")
    BigDecimal sumActiveRefundsForBooking(@Param("bookingId") UUID bookingId);
}
