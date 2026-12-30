package com.booking.booking.Repositories;

import com.booking.booking.Entities.PaymentAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentAttemptRepository extends JpaRepository<PaymentAttemptEntity, UUID> {
    Optional<PaymentAttemptEntity> findByBookingIdAndStatus(UUID bookingId, String status);
    Optional<PaymentAttemptEntity> findByRazorpayOrderId(String razorpayOrderId);
    Optional<PaymentAttemptEntity> findByIdempotencyKey(String idempotencyKey);
}
