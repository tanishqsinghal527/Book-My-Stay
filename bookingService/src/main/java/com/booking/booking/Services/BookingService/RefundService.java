package com.booking.booking.Services.BookingService;

import com.booking.booking.Entities.RefundEntity;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.RefundRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefundService {

    private static final Duration PROCESSING_LEASE = Duration.ofMinutes(2);
    private static final Duration BASE_BACKOFF = Duration.ofSeconds(30);
    private static final Duration MAX_BACKOFF = Duration.ofHours(1);

    private final RefundRepository refundRepository;
    private final BookingRepo bookingRepo;
    private final PaymentProvider paymentProvider;
    private final PlatformTransactionManager transactionManager;

    private record ClaimedRefund(
            UUID id,
            UUID claimToken,
            String paymentId,
            String idempotencyKey,
            BigDecimal refundAmount,
            String previousStatus,
            String providerRefundId,
            int retryCount,
            int maxRetries) {
    }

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
                .retryCount(0)
                .maxRetries(5)
                .nextAttemptAt(Instant.now())
                .build();
        return Optional.of(refundRepository.save(refund));
    }

    @Scheduled(fixedDelay = 30000)
    public void processPendingRefunds() {
        Instant now = Instant.now();
        Instant staleBefore = now.minus(PROCESSING_LEASE);
        List<UUID> ids = refundRepository.findClaimableRefundIds(now, staleBefore, PageRequest.of(0, 20));
        for (UUID refundId : ids) {
            dispatchSingleRefund(refundId);
        }
    }

    /**
     * Atomically claims a refund in a short transaction, reconciles/submits outside the DB lock,
     * and conditionally persists the final provider outcome only if the claim token still matches (B02).
     */
    public void dispatchSingleRefund(UUID refundId) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        ClaimedRefund claimed = tx.execute(status -> {
            Instant now = Instant.now();
            Instant staleBefore = now.minus(PROCESSING_LEASE);
            UUID token = UUID.randomUUID();
            RefundEntity existing = refundRepository.findById(refundId).orElse(null);
            if (existing == null) {
                return null;
            }
            String previousStatus = existing.getStatus();
            int updated = refundRepository.claimRefund(refundId, token, now, staleBefore);
            if (updated == 0) {
                return null;
            }
            return new ClaimedRefund(
                    existing.getId(),
                    token,
                    existing.getPaymentId(),
                    existing.getIdempotencyKey(),
                    existing.getRefundAmount(),
                    previousStatus,
                    existing.getProviderRefundId(),
                    existing.getRetryCount(),
                    existing.getMaxRetries());
        });

        if (claimed == null) {
            return;
        }

        try {
            long amountInPaise = claimed.refundAmount().multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();

            PaymentProvider.RefundResult result;
            // Reconcile provider state BEFORE submitting a new refund if we already have an ID or prior attempt
            if (claimed.providerRefundId() != null && !claimed.providerRefundId().isBlank()) {
                result = paymentProvider.fetchRefund(claimed.paymentId(), claimed.providerRefundId())
                        .orElseThrow(() -> new IllegalStateException("Refund " + claimed.providerRefundId() + " not found during reconciliation"));
            } else {
                Optional<PaymentProvider.RefundResult> existingAtProvider =
                        claimed.retryCount() > 0 || "PROCESSING".equals(claimed.previousStatus()) || "PROVIDER_PENDING".equals(claimed.previousStatus())
                                ? paymentProvider.findRefundByIdempotencyKey(claimed.paymentId(), claimed.idempotencyKey())
                                : Optional.empty();
                result = existingAtProvider.orElseGet(() ->
                        paymentProvider.createRefundDetailed(claimed.paymentId(), amountInPaise, claimed.idempotencyKey()));
            }

            if (result.isProcessed()) {
                finalizeClaim(tx, claimed, "SUCCEEDED", result.providerRefundId(), null, null, claimed.retryCount());
            } else if (result.isFailed()) {
                finalizeClaim(tx, claimed, "FAILED", result.providerRefundId(),
                        "Provider reported refund status failed", null, claimed.retryCount());
            } else {
                int nextRetries = claimed.retryCount() + 1;
                String nextStatus = nextRetries >= claimed.maxRetries() ? "RECONCILIATION_REQUIRED" : "PROVIDER_PENDING";
                Instant nextAttempt = nextRetries >= claimed.maxRetries() ? null : Instant.now().plus(computeBackoff(nextRetries));
                finalizeClaim(tx, claimed, nextStatus, result.providerRefundId(),
                        "Provider status=" + result.status(), nextAttempt, nextRetries);
            }
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.toString();
            String truncated = msg.length() > 500 ? msg.substring(0, 500) : msg;
            int nextRetries = claimed.retryCount() + 1;
            String nextStatus = nextRetries >= claimed.maxRetries() ? "RECONCILIATION_REQUIRED" : "PENDING";
            Instant nextAttempt = nextRetries >= claimed.maxRetries() ? null : Instant.now().plus(computeBackoff(nextRetries));
            finalizeClaim(tx, claimed, nextStatus, claimed.providerRefundId(), truncated, nextAttempt, nextRetries);
            log.warn("Refund dispatch attempt {}/{} failed for refund {}: {}",
                    nextRetries, claimed.maxRetries(), refundId, truncated);
        }
    }

    private void finalizeClaim(
            TransactionTemplate tx,
            ClaimedRefund claimed,
            String status,
            String providerRefundId,
            String lastError,
            Instant nextAttemptAt,
            int retryCount) {
        tx.executeWithoutResult(txStatus -> {
            int updated = refundRepository.markOutcomeIfClaimMatches(
                    claimed.id(), claimed.claimToken(), status, providerRefundId, lastError, nextAttemptAt, retryCount);
            if (updated == 0) {
                log.warn("Ignoring stale refund outcome callback for refundId={} (claimToken mismatch)", claimed.id());
            }
        });
    }

    private Duration computeBackoff(int retryCount) {
        long multiplier = 1L << Math.min(Math.max(retryCount - 1, 0), 7);
        Duration d = BASE_BACKOFF.multipliedBy(multiplier);
        return d.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : d;
    }
}
