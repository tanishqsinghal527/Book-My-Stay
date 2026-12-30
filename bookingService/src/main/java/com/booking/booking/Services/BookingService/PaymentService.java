package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.PaymentDTO.ConfirmPaymentReqDTO;
import com.booking.booking.DTO.PaymentDTO.CreatePaymentOrderResDTO;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Entities.PaymentAttemptEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.AccessDeniedException;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService implements IPaymentService {

    private static final String CURRENCY_INR = "INR";

    private final BookingRepo bookingRepo;
    private final BookingRoomsRepo bookingRoomsRepo;
    private final PaymentAttemptRepository paymentAttemptRepo;
    private final RoomAvailabilityRepo roomAvailabilityRepo;
    private final RoomInventoryTombstoneRepository tombstoneRepo;
    private final RefundService refundService;
    private final PaymentProvider paymentProvider;
    private final PlatformTransactionManager transactionManager;

    @Override
    public CreatePaymentOrderResDTO proceedToPay(UUID guestId, UUID bookingId) {
        BookingEntity booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found."));
        if (!booking.getGuestId().equals(guestId)) {
            throw new AccessDeniedException("You are not authorise to access this booking");
        }
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED) {
            throw new IllegalStateException("Booking is not in RESERVED state and cannot initiate payment");
        }
        if (booking.getReservedUntil() != null && Instant.now().isAfter(booking.getReservedUntil())) {
            throw new IllegalStateException("Reservation hold has expired and cannot initiate payment");
        }
        if (booking.getRazorPayOrderId() != null && !booking.getRazorPayOrderId().isBlank()) {
            return CreatePaymentOrderResDTO.builder()
                    .bookingId(bookingId)
                    .razorPayOrderId(booking.getRazorPayOrderId())
                    .totalPayableAmount(booking.getTotalPayableAmount())
                    .currency(CURRENCY_INR)
                    .build();
        }
        long amountInPaise = BigDecimal.valueOf(booking.getTotalPayableAmount())
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        if (amountInPaise <= 0) {
            throw new InvalidBookingException("Invalid payable amount");
        }

        // Persist attempt BEFORE calling external provider (B06)
        String attemptKey = "order:" + bookingId;
        PaymentAttemptEntity attempt = paymentAttemptRepo.findByIdempotencyKey(attemptKey)
                .orElseGet(() -> paymentAttemptRepo.saveAndFlush(PaymentAttemptEntity.builder()
                        .bookingId(bookingId)
                        .idempotencyKey(attemptKey)
                        .amountInPaise(amountInPaise)
                        .currency(CURRENCY_INR)
                        .status("CREATED")
                        .build()));

        if (attempt.getRazorpayOrderId() != null && !attempt.getRazorpayOrderId().isBlank()) {
            bindOrderToBooking(bookingId, attempt.getRazorpayOrderId());
            return CreatePaymentOrderResDTO.builder()
                    .bookingId(bookingId)
                    .razorPayOrderId(attempt.getRazorpayOrderId())
                    .totalPayableAmount(booking.getTotalPayableAmount())
                    .currency(CURRENCY_INR)
                    .build();
        }

        // External call performed outside DB row lock
        String razorPayOrderId = paymentProvider.createOrder(amountInPaise, CURRENCY_INR, bookingId.toString());
        attempt.setRazorpayOrderId(razorPayOrderId);
        paymentAttemptRepo.saveAndFlush(attempt);
        bindOrderToBooking(bookingId, razorPayOrderId);

        return CreatePaymentOrderResDTO.builder()
                .bookingId(bookingId)
                .razorPayOrderId(razorPayOrderId)
                .totalPayableAmount(booking.getTotalPayableAmount())
                .currency(CURRENCY_INR)
                .build();
    }

    protected void bindOrderToBooking(UUID bookingId, String razorPayOrderId) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                bookingRepo.findByIdForUpdate(bookingId).ifPresent(b -> {
                    if (b.getRazorPayOrderId() == null || b.getRazorPayOrderId().isBlank()) {
                        b.setRazorPayOrderId(razorPayOrderId);
                        bookingRepo.save(b);
                    }
                }));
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
            throw new IllegalStateException("Booking has already been paid for");
        }
        if (booking.getRazorPayOrderId() == null || !booking.getRazorPayOrderId().equals(dto.getRazorpayOrderId())) {
            throw new InvalidBookingException("Invalid order details");
        }
        if (!paymentProvider.verifySignature(dto.getRazorpayOrderId(), dto.getRazorpayPaymentId(), dto.getRazorpaySignature())) {
            throw new InvalidBookingException("Invalid payment signature");
        }

        // Verify payment status, order, amount and currency with trusted provider data (B06)
        long expectedPaise = BigDecimal.valueOf(booking.getTotalPayableAmount())
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        PaymentProvider.ProviderPaymentDetails details = paymentProvider.fetchPayment(dto.getRazorpayPaymentId());
        if (details == null
                || !dto.getRazorpayOrderId().equals(details.orderId())
                || details.amountInPaise() != expectedPaise
                || !CURRENCY_INR.equalsIgnoreCase(details.currency())
                || (!"captured".equalsIgnoreCase(details.status()) && !"authorized".equalsIgnoreCase(details.status()))) {
            throw new InvalidBookingException("Payment verification failed against provider records");
        }

        // Never revive expired or cancelled holds; reconcile late payment for refund instead (B01, B06)
        boolean expired = booking.getReservedUntil() != null && Instant.now().isAfter(booking.getReservedUntil());
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED || expired) {
            paymentAttemptRepo.findByRazorpayOrderId(dto.getRazorpayOrderId()).ifPresent(a -> {
                a.setRazorpayPaymentId(dto.getRazorpayPaymentId());
                a.setStatus("REQUIRES_RECONCILIATION");
                a.setLastError("Payment received after booking hold expired or was cancelled");
                paymentAttemptRepo.save(a);
            });
            refundService.recordPendingRefund(
                    bookingId, bookingId, dto.getRazorpayPaymentId(),
                    BigDecimal.valueOf(booking.getTotalPayableAmount()).setScale(2, RoundingMode.HALF_UP));
            throw new IllegalStateException("Booking hold has expired or was cancelled; payment recorded for refund reconciliation");
        }

        // Verify no room in this hold was deleted/retired while payment was in flight (B03)
        List<BookingRoomsEntity> rooms = bookingRoomsRepo.findByBookingId(bookingId);
        for (BookingRoomsEntity room : rooms) {
            var availability = roomAvailabilityRepo.findByRoomId(room.getRoomId());
            boolean deleted = tombstoneRepo.existsById(room.getRoomId())
                    || availability == null
                    || availability.getActiveStatus() != ActiveStatusEnums.ACTIVE;
            if (deleted) {
                refundService.recordPendingRefund(
                        bookingId, bookingId, dto.getRazorpayPaymentId(),
                        BigDecimal.valueOf(booking.getTotalPayableAmount()).setScale(2, RoundingMode.HALF_UP));
                throw new IllegalStateException("Room " + room.getRoomId() + " is no longer available; payment recorded for refund");
            }
        }

        booking.setRazorPayPaymentId(dto.getRazorpayPaymentId());
        booking.setBookingStatus(BookingStatusEnums.CONFIRMED);
        bookingRepo.save(booking);
        bookingRoomsRepo.updateStayStatusByBookingId(bookingId, StayStatusEnums.UPCOMING.name());
        paymentAttemptRepo.findByRazorpayOrderId(dto.getRazorpayOrderId()).ifPresent(a -> {
            a.setRazorpayPaymentId(dto.getRazorpayPaymentId());
            a.setStatus("PAID");
            paymentAttemptRepo.save(a);
        });
        return "Room Booked successfully";
    }
}
