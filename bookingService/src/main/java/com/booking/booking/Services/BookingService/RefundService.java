package com.booking.booking.Services.BookingService;

import com.booking.booking.Entities.RefundEntity;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.RefundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefundService {

    private final RefundRepository refundRepository;
    private final BookingRepo bookingRepo;
    private final PaymentProvider paymentProvider;

    @Transactional
    public Optional<RefundEntity> recordPendingRefund(UUID bookingId, UUID bookingRoomId, String paymentId, BigDecimal requestedAmount) {
        if (paymentId == null || paymentId.isBlank() || requestedAmount == null || requestedAmount.signum() <= 0) {
            return Optional.empty();
        }
        String key = "refund:" + bookingRoomId;
        Optional<RefundEntity> existing = refundRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return existing;
        }
        BigDecimal capturedTotal = bookingRepo.findById(bookingId)
                .map(b -> BigDecimal.valueOf(b.getTotalPayableAmount()).setScale(2, RoundingMode.HALF_UP))
                .orElse(requestedAmount);
        BigDecimal alreadyRefunded = refundRepository.sumActiveRefundsForBooking(bookingId);
        BigDecimal remaining = capturedTotal.subtract(alreadyRefunded).max(BigDecimal.ZERO);
        BigDecimal cappedAmount = requestedAmount.setScale(2, RoundingMode.HALF_UP).min(remaining);
        if (cappedAmount.signum() <= 0) {
            return Optional.empty();
        }
        RefundEntity refund = RefundEntity.builder()
                .bookingId(bookingId)
                .bookingRoomId(bookingRoomId)
                .paymentId(paymentId)
                .idempotencyKey(key)
                .refundAmount(cappedAmount)
                .status("PENDING")
                .build();
        return Optional.of(refundRepository.save(refund));
    }

    @Scheduled(fixedDelay = 30000)
    public void processPendingRefunds() {
        List<RefundEntity> pending = refundRepository.findByStatusOrderByCreatedAtAsc("PENDING", PageRequest.of(0, 20));
        for (RefundEntity refund : pending) {
            dispatchSingleRefund(refund.getId());
        }
    }

    @Transactional
    public void dispatchSingleRefund(UUID refundId) {
        RefundEntity refund = refundRepository.findById(refundId).orElse(null);
        if (refund == null || !"PENDING".equals(refund.getStatus())) {
            return;
        }
        try {
            long amountInPaise = refund.getRefundAmount().multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();
            String providerRefundId = paymentProvider.createRefund(
                    refund.getPaymentId(), amountInPaise, refund.getIdempotencyKey());
            refund.setProviderRefundId(providerRefundId);
            refund.setStatus("SUCCEEDED");
            refund.setLastError(null);
            refundRepository.save(refund);
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.toString();
            refund.setLastError(msg.length() > 500 ? msg.substring(0, 500) : msg);
            refundRepository.save(refund);
            log.warn("Refund dispatch failed for refund {} (will retry): {}", refundId, msg);
        }
    }
}
