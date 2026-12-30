package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.PaymentDTO.ConfirmPaymentReqDTO;
import com.booking.booking.DTO.PaymentDTO.CreatePaymentOrderResDTO;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Entities.PaymentAttemptEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Enums.ActiveStatusEnums;
import com.booking.booking.Enums.BookingStatusEnums;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.AccessDeniedException;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService implements IPaymentService {

    private static final String CURRENCY_INR = "INR";
    private static final Duration ORDER_CLAIM_LEASE = Duration.ofMinutes(2);

    private final BookingRepo bookingRepo;
    private final BookingRoomsRepo bookingRoomsRepo;
    private final PaymentAttemptRepository paymentAttemptRepo;
    private final RoomAvailabilityRepo roomAvailabilityRepo;
    private final RoomInventoryTombstoneRepository tombstoneRepo;
    private final RefundService refundService;
    private final PaymentProvider paymentProvider;
    private final PlatformTransactionManager transactionManager;

    private enum ConfirmOutcome {
        CONFIRMED,
        ALREADY_CONFIRMED,
        ALREADY_PAID_CONFLICT,
        EXPIRED_REFUND_RECORDED,
        UNAVAILABLE_REFUND_RECORDED,
        NOT_FOUND
    }

    private record OrderPrepResult(
            boolean alreadyOrdered,
            String orderId,
            double totalPayableAmount,
            long amountInPaise,
            UUID attemptId,
            UUID claimToken) {
    }

    private void checkBookingPayable(BookingEntity booking, UUID guestId, Instant now) {
        if (!Objects.equals(booking.getGuestId(), guestId)) {
            throw new AccessDeniedException("You are not authorise to access this booking");
        }
        if (booking.getBookingStatus() != BookingStatusEnums.RESERVED) {
            throw new IllegalStateException("Booking is not in RESERVED state and cannot initiate payment");
        }
        if (booking.getReservedUntil() != null && now.isAfter(booking.getReservedUntil())) {
            throw new IllegalStateException("Reservation hold has expired and cannot initiate payment");
        }
        // Reject legacy pre-migration holds created before today that have no deadline (B01)
        if (booking.getReservedUntil() == null && booking.getCreatedAt() != null
                && booking.getCreatedAt().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Legacy reservation hold requires reconciliation before payment");
        }
    }

    @Override
    public CreatePaymentOrderResDTO proceedToPay(UUID guestId, UUID bookingId) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        String attemptKey = "order:" + bookingId;

        OrderPrepResult prep = claimOrderAttempt(tx, guestId, bookingId, attemptKey);
        if (prep.alreadyOrdered()) {
            return CreatePaymentOrderResDTO.builder()
                    .bookingId(bookingId)
                    .razorPayOrderId(prep.orderId())
                    .totalPayableAmount(prep.totalPayableAmount())
                    .currency(CURRENCY_INR)
                    .build();
        }

        // External order creation strictly outside DB row lock (B06)
        String razorPayOrderId;
        try {
            razorPayOrderId = paymentProvider.createOrder(prep.amountInPaise(), CURRENCY_INR, bookingId.toString());
        } catch (RuntimeException ex) {
            releaseOrderClaimOnFailure(tx, prep.attemptId(), prep.claimToken(), ex.getMessage());
            throw ex;
        }

        // Recheck hold validity atomically when binding order ID (B06)
        String boundOrderId = tx.execute(status -> {
            BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                    .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found."));
            PaymentAttemptEntity attempt = paymentAttemptRepo.findById(prep.attemptId()).orElse(null);
            if (attempt != null && Objects.equals(attempt.getClaimToken(), prep.claimToken())) {
                attempt.setRazorpayOrderId(razorPayOrderId);
                attempt.setClaimToken(null);
                attempt.setLockedAt(null);
                attempt.setStatus("CREATED");
                paymentAttemptRepo.save(attempt);
            }
            if (booking.getRazorPayOrderId() != null && !booking.getRazorPayOrderId().isBlank()) {
                return booking.getRazorPayOrderId();
            }
            if (booking.getBookingStatus() != BookingStatusEnums.RESERVED
                    || (booking.getReservedUntil() != null && Instant.now().isAfter(booking.getReservedUntil()))) {
                if (attempt != null) {
                    attempt.setStatus("REQUIRES_RECONCILIATION");
                    attempt.setLastError("Order created after reservation hold expired or changed state");
                    paymentAttemptRepo.save(attempt);
                }
                return null;
            }
            booking.setRazorPayOrderId(razorPayOrderId);
            bookingRepo.save(booking);
            return razorPayOrderId;
        });

        if (boundOrderId == null) {
            throw new IllegalStateException("Reservation hold expired before payment order could be bound");
        }
        return CreatePaymentOrderResDTO.builder()
                .bookingId(bookingId)
                .razorPayOrderId(boundOrderId)
                .totalPayableAmount(prep.totalPayableAmount())
                .currency(CURRENCY_INR)
                .build();
    }

    private OrderPrepResult claimOrderAttempt(TransactionTemplate tx, UUID guestId, UUID bookingId, String attemptKey) {
        try {
            return tx.execute(status -> {
                Instant now = Instant.now();
                BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                        .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found."));
                checkBookingPayable(booking, guestId, now);
                if (booking.getRazorPayOrderId() != null && !booking.getRazorPayOrderId().isBlank()) {
                    return new OrderPrepResult(true, booking.getRazorPayOrderId(), booking.getTotalPayableAmount(), 0L, null, null);
                }
                long amountInPaise = BigDecimal.valueOf(booking.getTotalPayableAmount())
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(0, RoundingMode.HALF_UP)
                        .longValueExact();
                if (amountInPaise <= 0) {
                    throw new InvalidBookingException("Invalid payable amount");
                }
                Optional<PaymentAttemptEntity> existingOpt = paymentAttemptRepo.findByIdempotencyKeyForUpdate(attemptKey);
                if (existingOpt.isPresent()) {
                    PaymentAttemptEntity existing = existingOpt.get();
                    if (existing.getRazorpayOrderId() != null && !existing.getRazorpayOrderId().isBlank()) {
                        booking.setRazorPayOrderId(existing.getRazorpayOrderId());
                        bookingRepo.save(booking);
                        return new OrderPrepResult(true, existing.getRazorpayOrderId(), booking.getTotalPayableAmount(), 0L, existing.getId(), null);
                    }
                    if ("CREATING".equals(existing.getStatus()) && existing.getLockedAt() != null
                            && existing.getLockedAt().isAfter(now.minus(ORDER_CLAIM_LEASE))) {
                        throw new IllegalStateException("Payment order creation is already in progress for this booking");
                    }
                    UUID claim = UUID.randomUUID();
                    existing.setStatus("CREATING");
                    existing.setClaimToken(claim);
                    existing.setLockedAt(now);
                    paymentAttemptRepo.saveAndFlush(existing);
                    return new OrderPrepResult(false, null, booking.getTotalPayableAmount(), amountInPaise, existing.getId(), claim);
                }
                UUID claim = UUID.randomUUID();
                PaymentAttemptEntity created = paymentAttemptRepo.saveAndFlush(PaymentAttemptEntity.builder()
                        .bookingId(bookingId)
                        .idempotencyKey(attemptKey)
                        .amountInPaise(amountInPaise)
                        .currency(CURRENCY_INR)
                        .status("CREATING")
                        .claimToken(claim)
                        .lockedAt(now)
                        .build());
                return new OrderPrepResult(false, null, booking.getTotalPayableAmount(), amountInPaise, created.getId(), claim);
            });
        } catch (DataIntegrityViolationException dup) {
            TransactionTemplate fresh = new TransactionTemplate(transactionManager);
            fresh.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            return fresh.execute(status -> {
                PaymentAttemptEntity existing = paymentAttemptRepo.findByIdempotencyKey(attemptKey)
                        .orElseThrow(() -> new IllegalStateException("Concurrent payment order initialization conflict", dup));
                if (existing.getRazorpayOrderId() != null && !existing.getRazorpayOrderId().isBlank()) {
                    BookingEntity booking = bookingRepo.findById(bookingId).orElseThrow();
                    return new OrderPrepResult(true, existing.getRazorpayOrderId(), booking.getTotalPayableAmount(), 0L, existing.getId(), null);
                }
                throw new IllegalStateException("Payment order creation is already in progress for this booking");
            });
        }
    }

    private void releaseOrderClaimOnFailure(TransactionTemplate tx, UUID attemptId, UUID claimToken, String error) {
        if (attemptId == null || claimToken == null) {
            return;
        }
        tx.executeWithoutResult(status -> paymentAttemptRepo.findById(attemptId).ifPresent(a -> {
            if (Objects.equals(a.getClaimToken(), claimToken)) {
                a.setStatus("FAILED");
                a.setClaimToken(null);
                a.setLockedAt(null);
                String msg = error != null ? error : "order creation failed";
                a.setLastError(msg.length() > 500 ? msg.substring(0, 500) : msg);
                paymentAttemptRepo.save(a);
            }
        }));
    }

    @Override
    public String confirmPayment(UUID guestId, UUID bookingId, ConfirmPaymentReqDTO dto) throws Exception {
        if (dto == null || dto.getRazorpayOrderId() == null || dto.getRazorpayPaymentId() == null
                || dto.getRazorpaySignature() == null) {
            throw new InvalidBookingException("razorpayOrderId, razorpayPaymentId and razorpaySignature are required");
        }

        // Phase 1: fast read-only pre-check outside lock (B06)
        BookingEntity snapshot = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking with id: " + bookingId + " not found"));
        if (!Objects.equals(snapshot.getGuestId(), guestId)) {
            throw new AccessDeniedException("You are not authorise to access this booking");
        }
        if (snapshot.getBookingStatus() == BookingStatusEnums.CONFIRMED) {
            if (dto.getRazorpayPaymentId().equals(snapshot.getRazorPayPaymentId())) {
                return "Room Booked successfully";
            }
            throw new IllegalStateException("Booking has already been paid for");
        }
        if (snapshot.getRazorPayOrderId() == null || !snapshot.getRazorPayOrderId().equals(dto.getRazorpayOrderId())) {
            throw new InvalidBookingException("Invalid order details");
        }
        if (!paymentProvider.verifySignature(dto.getRazorpayOrderId(), dto.getRazorpayPaymentId(), dto.getRazorpaySignature())) {
            throw new InvalidBookingException("Invalid payment signature");
        }

        // Phase 2: remote provider fetch strictly outside DB locks (B06)
        long expectedPaise = BigDecimal.valueOf(snapshot.getTotalPayableAmount())
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        PaymentProvider.ProviderPaymentDetails details = paymentProvider.fetchPayment(dto.getRazorpayPaymentId());
        if (details == null
                || !dto.getRazorpayOrderId().equals(details.orderId())
                || details.amountInPaise() != expectedPaise
                || !CURRENCY_INR.equalsIgnoreCase(details.currency())) {
            throw new InvalidBookingException("Payment verification failed against provider records");
        }
        // Only CAPTURED funds may confirm a stay; authorized-only must NOT confirm (B06)
        if (!"captured".equalsIgnoreCase(details.status())) {
            throw new InvalidBookingException("Payment status is '" + details.status() + "'; only captured payments can confirm a booking");
        }

        // Phase 3: unified lock order (sorted inventory IDs -> booking -> fresh lines) in a COMMITTED transaction (B03, B06)
        List<BookingRoomsEntity> preLines = bookingRoomsRepo.findByBookingId(bookingId);
        List<UUID> sortedRoomIds = preLines.stream()
                .map(BookingRoomsEntity::getRoomId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();

        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        ConfirmOutcome outcome = tx.execute(status -> {
            // Lock room inventory masters in deterministic sorted order first (matches deleteRoomFromAvailability)
            Map<UUID, RoomAvailabilityEntity> lockedMasters = new HashMap<>();
            for (UUID roomId : sortedRoomIds) {
                roomAvailabilityRepo.findByRoomIdForUpdate(roomId)
                        .ifPresent(m -> lockedMasters.put(roomId, m));
            }

            BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId).orElse(null);
            if (booking == null) {
                return ConfirmOutcome.NOT_FOUND;
            }
            if (!Objects.equals(booking.getGuestId(), guestId)) {
                throw new AccessDeniedException("You are not authorise to access this booking");
            }
            if (booking.getBookingStatus() == BookingStatusEnums.CONFIRMED) {
                return dto.getRazorpayPaymentId().equals(booking.getRazorPayPaymentId())
                        ? ConfirmOutcome.ALREADY_CONFIRMED
                        : ConfirmOutcome.ALREADY_PAID_CONFLICT;
            }

            boolean expired = booking.getReservedUntil() != null && Instant.now().isAfter(booking.getReservedUntil());
            boolean legacyExpired = booking.getReservedUntil() == null && booking.getCreatedAt() != null
                    && booking.getCreatedAt().isBefore(LocalDate.now());
            if (booking.getBookingStatus() != BookingStatusEnums.RESERVED || expired || legacyExpired) {
                recordRefundAndReconciliation(bookingId, booking.getTotalPayableAmount(), dto,
                        "Captured payment received after booking hold expired or was cancelled");
                // Return normally so refund record COMMITS before HTTP 409 is thrown! (B06)
                return ConfirmOutcome.EXPIRED_REFUND_RECORDED;
            }

            List<BookingRoomsEntity> rooms = bookingRoomsRepo.findByBookingId(bookingId);
            for (BookingRoomsEntity room : rooms) {
                RoomAvailabilityEntity master = lockedMasters.get(room.getRoomId());
                if (master == null) {
                    master = roomAvailabilityRepo.findByRoomIdForUpdate(room.getRoomId()).orElse(null);
                }
                boolean roomDeleted = tombstoneRepo.findById(room.getRoomId())
                        .map(com.booking.booking.Entities.RoomInventoryTombstoneEntity::isDeleted)
                        .orElse(false);
                boolean deletedOrInactive = roomDeleted
                        || master == null
                        || master.getActiveStatus() != ActiveStatusEnums.ACTIVE;
                if (deletedOrInactive) {
                    recordRefundAndReconciliation(bookingId, booking.getTotalPayableAmount(), dto,
                            "Room " + room.getRoomId() + " retired or unavailable during payment confirmation");
                    // Return normally so refund record COMMITS before HTTP 409 is thrown! (B06)
                    return ConfirmOutcome.UNAVAILABLE_REFUND_RECORDED;
                }
            }

            booking.setRazorPayPaymentId(dto.getRazorpayPaymentId());
            booking.setBookingStatus(BookingStatusEnums.CONFIRMED);
            bookingRepo.save(booking);
            bookingRoomsRepo.updateStayStatusByBookingId(bookingId, StayStatusEnums.UPCOMING.name());
            paymentAttemptRepo.findByRazorpayOrderId(dto.getRazorpayOrderId()).ifPresent(a -> {
                a.setRazorpayPaymentId(dto.getRazorpayPaymentId());
                a.setStatus("PAID");
                a.setLastError(null);
                paymentAttemptRepo.save(a);
            });
            return ConfirmOutcome.CONFIRMED;
        });

        // Phase 4: translate committed outcome into HTTP response/exception AFTER commit (B06)
        if (outcome == null || outcome == ConfirmOutcome.NOT_FOUND) {
            throw new NotFoundException("Booking with id: " + bookingId + " not found");
        }
        return switch (outcome) {
            case CONFIRMED, ALREADY_CONFIRMED -> "Room Booked successfully";
            case ALREADY_PAID_CONFLICT -> throw new IllegalStateException("Booking has already been paid for");
            case EXPIRED_REFUND_RECORDED -> throw new IllegalStateException(
                    "Booking hold has expired or was cancelled; captured payment recorded for refund reconciliation");
            case UNAVAILABLE_REFUND_RECORDED -> throw new IllegalStateException(
                    "One or more rooms are no longer available; captured payment recorded for refund reconciliation");
            case NOT_FOUND -> throw new NotFoundException("Booking with id: " + bookingId + " not found");
        };
    }

    private void recordRefundAndReconciliation(UUID bookingId, double totalPayableAmount, ConfirmPaymentReqDTO dto, String reason) {
        paymentAttemptRepo.findByRazorpayOrderId(dto.getRazorpayOrderId()).ifPresent(a -> {
            a.setRazorpayPaymentId(dto.getRazorpayPaymentId());
            a.setStatus("REQUIRES_RECONCILIATION");
            a.setLastError(reason.length() > 500 ? reason.substring(0, 500) : reason);
            paymentAttemptRepo.save(a);
        });
        refundService.recordPendingRefund(
                bookingId,
                bookingId,
                dto.getRazorpayPaymentId(),
                BigDecimal.valueOf(totalPayableAmount).setScale(2, RoundingMode.HALF_UP));
    }
}
