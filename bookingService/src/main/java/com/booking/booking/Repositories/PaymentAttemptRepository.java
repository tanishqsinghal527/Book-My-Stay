package com.booking.booking.Repositories;

import com.booking.booking.Entities.PaymentAttemptEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentAttemptRepository extends JpaRepository<PaymentAttemptEntity, UUID> {
    Optional<PaymentAttemptEntity> findByBookingIdAndStatus(UUID bookingId, String status);
    Optional<PaymentAttemptEntity> findByRazorpayOrderId(String razorpayOrderId);
    Optional<PaymentAttemptEntity> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentAttemptEntity p WHERE p.idempotencyKey = :key")
    Optional<PaymentAttemptEntity> findByIdempotencyKeyForUpdate(@Param("key") String key);
}
