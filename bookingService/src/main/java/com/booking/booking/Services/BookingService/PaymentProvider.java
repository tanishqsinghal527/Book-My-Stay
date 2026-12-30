package com.booking.booking.Services.BookingService;

import java.util.Optional;

public interface PaymentProvider {

    String createOrder(long amountInPaise, String currency, String receipt);

    boolean verifySignature(String orderId, String paymentId, String signature);

    ProviderPaymentDetails fetchPayment(String paymentId);

    String createRefund(String paymentId, long amountInPaise, String idempotencyKey);

    default RefundResult createRefundDetailed(String paymentId, long amountInPaise, String idempotencyKey) {
        String id = createRefund(paymentId, amountInPaise, idempotencyKey);
        return new RefundResult(id, "pending");
    }

    default Optional<RefundResult> findRefundByIdempotencyKey(String paymentId, String idempotencyKey) {
        return Optional.empty();
    }

    default Optional<RefundResult> fetchRefund(String paymentId, String providerRefundId) {
        return Optional.empty();
    }

    record ProviderPaymentDetails(String paymentId, String orderId, long amountInPaise, String currency, String status) {
    }

    record RefundResult(String providerRefundId, String status) {
        public boolean isProcessed() {
            return "processed".equalsIgnoreCase(status);
        }

        public boolean isFailed() {
            return "failed".equalsIgnoreCase(status);
        }
    }
}
