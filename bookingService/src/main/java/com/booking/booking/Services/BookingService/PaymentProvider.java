package com.booking.booking.Services.BookingService;

import java.math.BigDecimal;

public interface PaymentProvider {

    String createOrder(long amountInPaise, String currency, String receipt);

    boolean verifySignature(String orderId, String paymentId, String signature);

    ProviderPaymentDetails fetchPayment(String paymentId);

    String createRefund(String paymentId, long amountInPaise, String idempotencyKey);

    record ProviderPaymentDetails(String paymentId, String orderId, long amountInPaise, String currency, String status) {
    }
}
