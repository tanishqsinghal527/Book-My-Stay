package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.PaymentDTO.ConfirmPaymentReqDTO;
import com.booking.booking.DTO.PaymentDTO.CreatePaymentOrderResDTO;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.AccessDeniedException;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService implements IPaymentService {

    private final BookingRepo bookingRepo;
    private final BookingRoomsRepo bookingRoomsRepo;

    @Value("${razorpay.key.id}")
    private String razorPayAPIKey;

    @Value("${razorpay.key.secret}")
    private String razorPaySecret;

    private final String currency1 = "INR";

    @Override
    @Transactional
    public CreatePaymentOrderResDTO proceedToPay(UUID guestId, UUID bookingId) throws RazorpayException {
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found."));
        if (!booking.getGuestId().equals(guestId)) {
            throw new AccessDeniedException("You are not authorise to access this booking");
        }
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED) {
            throw new InvalidBookingException("Booking is not in RESERVED state and cannot initiate payment");
        }
        // Idempotent order initiation: reuse existing Razorpay order if already created
        if (booking.getRazorPayOrderId() != null && !booking.getRazorPayOrderId().isBlank()) {
            return CreatePaymentOrderResDTO.builder()
                    .bookingId(bookingId)
                    .razorPayOrderId(booking.getRazorPayOrderId())
                    .totalPayableAmount(booking.getTotalPayableAmount())
                    .currency(currency1)
                    .build();
        }
        RazorpayClient razorpayClient = new RazorpayClient(razorPayAPIKey, razorPaySecret);
        long amountInPaise = Math.round(booking.getTotalPayableAmount() * 100.0);
        if (amountInPaise <= 0) {
            throw new InvalidBookingException("Invalid payable amount");
        }
        JSONObject orderReq = new JSONObject();
        orderReq.put("amount", amountInPaise);
        orderReq.put("currency", currency1);
        orderReq.put("receipt", booking.getId().toString());
        Order order = razorpayClient.orders.create(orderReq);
        String razorPayId = order.get("id");
        booking.setRazorPayOrderId(razorPayId);
        bookingRepo.save(booking);
        return CreatePaymentOrderResDTO.builder()
                .bookingId(bookingId)
                .razorPayOrderId(razorPayId)
                .totalPayableAmount(booking.getTotalPayableAmount())
                .currency(currency1)
                .build();
    }

    @Override
    @Transactional
    public String confirmPayment(UUID guestId, UUID bookingId, ConfirmPaymentReqDTO dto) throws Exception {
        if (dto == null || dto.getRazorpayOrderId() == null || dto.getRazorpayPaymentId() == null
                || dto.getRazorpaySignature() == null) {
            throw new InvalidBookingException("razorpayOrderId, razorpayPaymentId and razorpaySignature are required");
        }
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found"));
        if (!booking.getGuestId().equals(guestId)) {
            throw new AccessDeniedException("You are not authorise to access this booking");
        }
        if (booking.getBookingStatus() == BookingStatusEnums.CONFIRMED) {
            if (dto.getRazorpayPaymentId().equals(booking.getRazorPayPaymentId())) {
                return "Room Booked successfully";
            }
            throw new InvalidBookingException("Booking has already been paid for");
        }
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED) {
            throw new InvalidBookingException("Booking is not eligible for payment (status=" + booking.getBookingStatus() + ")");
        }
        if (booking.getRazorPayOrderId() == null || !booking.getRazorPayOrderId().equals(dto.getRazorpayOrderId())) {
            throw new InvalidBookingException("Invalid order details");
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("razorpay_order_id", dto.getRazorpayOrderId());
        jsonObject.put("razorpay_payment_id", dto.getRazorpayPaymentId());
        jsonObject.put("razorpay_signature", dto.getRazorpaySignature());
        boolean isValid = Utils.verifyPaymentSignature(jsonObject, razorPaySecret);
        if (!isValid) {
            throw new InvalidBookingException("Invalid payment signature");
        }
        booking.setRazorPayPaymentId(dto.getRazorpayPaymentId());
        booking.setBookingStatus(BookingStatusEnums.CONFIRMED);
        bookingRepo.save(booking);
        bookingRoomsRepo.updateStayStatusByBookingId(bookingId, StayStatusEnums.UPCOMING.name());
        return "Room Booked successfully";
    }
}
