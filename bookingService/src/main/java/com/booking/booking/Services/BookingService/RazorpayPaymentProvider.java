package com.booking.booking.Services.BookingService;

import com.razorpay.*;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class RazorpayPaymentProvider implements PaymentProvider {

    private final String keyId;
    private final String keySecret;

    public RazorpayPaymentProvider(
            @Value("${razorpay.key.id}") String keyId,
            @Value("${razorpay.key.secret}") String keySecret) {
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    private RazorpayClient client() throws RazorpayException {
        return new RazorpayClient(keyId, keySecret);
    }

    @Override
    public String createOrder(long amountInPaise, String currency, String receipt) {
        try {
            JSONObject orderReq = new JSONObject();
            orderReq.put("amount", amountInPaise);
            orderReq.put("currency", currency);
            orderReq.put("receipt", receipt);
            Order order = client().orders.create(orderReq);
            return order.get("id");
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to create Razorpay order", e);
        }
    }

    @Override
    public boolean verifySignature(String orderId, String paymentId, String signature) {
        try {
            JSONObject json = new JSONObject();
            json.put("razorpay_order_id", orderId);
            json.put("razorpay_payment_id", paymentId);
            json.put("razorpay_signature", signature);
            return Utils.verifyPaymentSignature(json, keySecret);
        } catch (RazorpayException e) {
            log.warn("Signature verification error for order {}", orderId, e);
            return false;
        }
    }

    @Override
    public ProviderPaymentDetails fetchPayment(String paymentId) {
        try {
            Payment payment = client().payments.fetch(paymentId);
            long amount = Long.parseLong(payment.get("amount").toString());
            return new ProviderPaymentDetails(
                    payment.get("id").toString(),
                    payment.get("order_id") != null ? payment.get("order_id").toString() : null,
                    amount,
                    payment.get("currency") != null ? payment.get("currency").toString() : "",
                    payment.get("status") != null ? payment.get("status").toString() : ""
            );
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to fetch Razorpay payment " + paymentId, e);
        }
    }

    @Override
    public String createRefund(String paymentId, long amountInPaise, String idempotencyKey) {
        return createRefundDetailed(paymentId, amountInPaise, idempotencyKey).providerRefundId();
    }

    @Override
    public RefundResult createRefundDetailed(String paymentId, long amountInPaise, String idempotencyKey) {
        try {
            JSONObject refundReq = new JSONObject();
            refundReq.put("amount", amountInPaise);
            refundReq.put("receipt", idempotencyKey);
            JSONObject notes = new JSONObject();
            notes.put("idempotency_key", idempotencyKey);
            refundReq.put("notes", notes);
            Refund refund = client().payments.refund(paymentId, refundReq);
            String id = refund.get("id").toString();
            Object statusObj = refund.get("status");
            String status = statusObj != null ? statusObj.toString() : "pending";
            return new RefundResult(id, status);
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to create Razorpay refund for payment " + paymentId, e);
        }
    }

    @Override
    public Optional<RefundResult> findRefundByIdempotencyKey(String paymentId, String idempotencyKey) {
        try {
            List<Refund> refunds = client().payments.fetchAllRefunds(paymentId);
            for (Refund r : refunds) {
                Object receipt = r.has("receipt") ? r.get("receipt") : null;
                Object notesObj = r.has("notes") ? r.get("notes") : null;
                String noteKey = null;
                if (notesObj instanceof JSONObject notes && notes.has("idempotency_key")) {
                    noteKey = String.valueOf(notes.get("idempotency_key"));
                }
                if (idempotencyKey.equals(String.valueOf(receipt)) || idempotencyKey.equals(noteKey)) {
                    String status = r.has("status") ? String.valueOf(r.get("status")) : "pending";
                    return Optional.of(new RefundResult(String.valueOf(r.get("id")), status));
                }
            }
            return Optional.empty();
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to reconcile Razorpay refunds for payment " + paymentId, e);
        }
    }

    @Override
    public Optional<RefundResult> fetchRefund(String paymentId, String providerRefundId) {
        try {
            Refund r = client().payments.fetchRefund(paymentId, providerRefundId);
            String status = r.has("status") ? String.valueOf(r.get("status")) : "pending";
            return Optional.of(new RefundResult(String.valueOf(r.get("id")), status));
        } catch (RazorpayException e) {
            throw new RuntimeException("Failed to fetch Razorpay refund " + providerRefundId, e);
        }
    }
}
