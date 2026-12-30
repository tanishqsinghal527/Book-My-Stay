package com.booking.booking;

import com.booking.booking.Controllers.AvailabilityController;
import com.booking.booking.DTO.PaymentDTO.ConfirmPaymentReqDTO;
import com.booking.booking.DTO.ReadDTO.BookingReadDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Entities.*;
import com.booking.booking.Enums.*;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Gateway.Gateway;
import com.booking.booking.Gateway.IPropertyGateway;
import com.booking.booking.Mapper.BookingReadMapper;
import com.booking.booking.Mapper.BookingResMapper;
import com.booking.booking.Mapper.ContextMapper;
import com.booking.booking.Repositories.*;
import com.booking.booking.Services.AvailabilityService.AvailabilityService;
import com.booking.booking.Services.AvailabilityService.RoomInventoryTxHelper;
import com.booking.booking.Services.BookingService.*;
import com.booking.booking.Services.BookingService.BookingSteps.CancelBookingReservation;
import com.booking.booking.Services.BookingService.BookingSteps.CheckAvailabilityAndReserveStep;
import com.booking.booking.Services.IPriceService;
import com.booking.booking.Services.IPropertyService;
import com.booking.booking.Services.PropertyService;
import com.booking.booking.Services.Publisher.PublishToRedis;
import com.booking.booking.Util.PriceUtil;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.bind.annotation.RequestBody;
import retrofit2.http.GET;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BookingIntegrationFixesTest {

    private static PlatformTransactionManager trackingTxManager(AtomicInteger commits) {
        return new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                return new SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) {
                commits.incrementAndGet();
            }

            @Override
            public void rollback(TransactionStatus status) {
            }
        };
    }

    private AvailabilityService createAvailabilityService(
            AvailabilityRepo availRepo,
            RoomAvailabilityRepo roomAvailRepo,
            IBookingModifyService modifyService,
            ProcessedRoomEventRepository processedRepo,
            RoomInventoryTombstoneRepository tombstoneRepo,
            BookingRoomsRepo bookingRoomsRepo,
            CancelBookingReservation cancelStep) {
        return new AvailabilityService(availRepo, roomAvailRepo, modifyService,
                mock(RoomInventoryTxHelper.class), processedRepo, tombstoneRepo, bookingRoomsRepo, cancelStep);
    }

    @Test
    void propertyGatewayUrlAndControllerRequestBodyAnnotationsAreCorrect() throws Exception {
        Method getProp = IPropertyGateway.class.getMethod("getPropertyById", UUID.class);
        assertEquals("/api/v1/catalogue/internal/properties/{propertyId}", getProp.getAnnotation(GET.class).value());

        Method patchStatus = AvailabilityController.class.getMethod("changeAvailabilityStatus", RoomEventInterserviceDTO.class);
        assertTrue(patchStatus.getParameters()[0].isAnnotationPresent(RequestBody.class));

        Method deleteRoom = AvailabilityController.class.getMethod("deleteRoomFromAvailability", RoomEventInterserviceDTO.class);
        assertTrue(deleteRoom.getParameters()[0].isAnnotationPresent(RequestBody.class));
    }

    @Test
    void gatewayContractHandles404MalformedJsonAnd500Distinctly() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        UUID missingId = UUID.randomUUID();
        UUID badJsonId = UUID.randomUUID();
        UUID failId = UUID.randomUUID();

        server.createContext("/api/v1/catalogue/internal/properties/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith(missingId.toString())) {
                exchange.sendResponseHeaders(404, -1);
            } else if (path.endsWith(badJsonId.toString())) {
                byte[] body = "{not-json".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            } else {
                exchange.sendResponseHeaders(500, -1);
            }
            exchange.close();
        });
        server.start();
        try {
            Gateway gateway = new Gateway("http://127.0.0.1:" + port);
            assertNull(gateway.getPropertyById(missingId));
            assertThrows(RuntimeException.class, () -> gateway.getPropertyById(badJsonId));
            assertThrows(RuntimeException.class, () -> gateway.getPropertyById(failId));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void inactiveV2BeforeActiveV1AndStaleDeleteAreIgnoredByVersionHighWater() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        ProcessedRoomEventRepository processedRepo = mock(ProcessedRoomEventRepository.class);
        RoomInventoryTombstoneRepository tombstoneRepo = mock(RoomInventoryTombstoneRepository.class);
        when(processedRepo.insertIgnoreReceipt(any(), any(), any())).thenReturn(1);

        Map<UUID, RoomInventoryTombstoneEntity> store = new HashMap<>();
        when(tombstoneRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(store.get(inv.getArgument(0))));
        when(tombstoneRepo.save(any())).thenAnswer(inv -> {
            RoomInventoryTombstoneEntity e = inv.getArgument(0);
            store.put(e.getRoomId(), e);
            return e;
        });

        IBookingModifyService modifyService = mock(IBookingModifyService.class);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, modifyService, processedRepo, tombstoneRepo,
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        UUID roomId = UUID.randomUUID();
        // INACTIVE v2 arrives on missing master -> records high-water 2 (deleted=false) and throws NotFoundException (B05, C01)
        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.changeAvailabilityStatus(
                RoomEventInterserviceDTO.builder().eventId(UUID.randomUUID()).roomId(roomId)
                        .roomVersion(2L).roomActiveStatus(ActiveStatusEnums.INACTIVE).build()));
        assertEquals(2L, store.get(roomId).getLastVersion());
        assertFalse(store.get(roomId).isDeleted());

        // Late ACTIVE v1 must NOT create stock (C01)
        String res = service.addRoomsForAvailability(RoomEventInterserviceDTO.builder()
                .eventId(UUID.randomUUID()).roomId(roomId).noOfRooms(5).roomVersion(1L)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE).roomVerificationStatus(VerificationStatusEnums.VERIFIED).build());
        assertTrue(res.contains("Ignored"));
        verify(roomAvailRepo, never()).save(any());

        // DELETE v7 -> DELETE v5 -> ACTIVE v6: stale delete does not cancel or lower tombstone; v6 ignored (C01)
        UUID delRoom = UUID.randomUUID();
        service.deleteRoomFromAvailability(RoomEventInterserviceDTO.builder()
                .eventId(UUID.randomUUID()).roomId(delRoom).roomVersion(7L).build());
        assertEquals(7L, store.get(delRoom).getLastVersion());
        assertTrue(store.get(delRoom).isDeleted());
        clearInvocations(modifyService);

        service.deleteRoomFromAvailability(RoomEventInterserviceDTO.builder()
                .eventId(UUID.randomUUID()).roomId(delRoom).roomVersion(5L).build());
        assertEquals(7L, store.get(delRoom).getLastVersion());
        verify(modifyService, never()).cancelBookingByRoomId(delRoom);

        service.addRoomsForAvailability(RoomEventInterserviceDTO.builder()
                .eventId(UUID.randomUUID()).roomId(delRoom).noOfRooms(5).roomVersion(6L)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE).roomVerificationStatus(VerificationStatusEnums.VERIFIED).build());
        verify(roomAvailRepo, never()).save(any());
    }

    @Test
    void duplicateEventReceiptSkipsSideEffectsAtomically() {
        ProcessedRoomEventRepository processedRepo = mock(ProcessedRoomEventRepository.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        when(processedRepo.insertIgnoreReceipt(any(), any(), any())).thenReturn(0); // duplicate claim lost

        AvailabilityService service = createAvailabilityService(
                mock(AvailabilityRepo.class), roomAvailRepo, mock(IBookingModifyService.class),
                processedRepo, mock(RoomInventoryTombstoneRepository.class),
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        String res = service.deleteRoomFromAvailability(RoomEventInterserviceDTO.builder()
                .eventId(UUID.randomUUID()).roomId(UUID.randomUUID()).roomVersion(1L).build());
        assertEquals("Duplicate event ignored", res);
        verify(roomAvailRepo, never()).deleteByRoomId(any());
    }

    @Test
    void availabilityListsFilterHistoricalDatesAndInactiveRooms() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, mock(IBookingModifyService.class),
                mock(ProcessedRoomEventRepository.class), mock(RoomInventoryTombstoneRepository.class),
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        UUID roomId = UUID.randomUUID();
        when(roomAvailRepo.findByRoomId(roomId)).thenReturn(
                RoomAvailabilityEntity.builder().roomId(roomId).activeStatus(ActiveStatusEnums.INACTIVE).build());
        assertTrue(service.getAvailableDates(roomId).getDates().isEmpty());
        assertTrue(service.getUnavailableDates(roomId).getDates().isEmpty());

        when(roomAvailRepo.findByRoomId(roomId)).thenReturn(
                RoomAvailabilityEntity.builder().roomId(roomId).activeStatus(ActiveStatusEnums.ACTIVE).build());
        LocalDate today = LocalDate.now();
        when(availRepo.findAvailableDatesInWindow(roomId, today, today.plusDays(10)))
                .thenReturn(List.of(AvailabilityEntity.builder().date(today).noOfRoomsLeft(2).build()));
        when(availRepo.findBookedDatesInWindow(roomId, today, today.plusDays(10)))
                .thenReturn(List.of(AvailabilityEntity.builder().date(today.plusDays(1)).noOfRoomsLeft(0).build()));

        assertEquals(List.of(today), service.getAvailableDates(roomId).getDates());
        assertEquals(List.of(today.plusDays(1)), service.getUnavailableDates(roomId).getDates());
    }

    @Test
    void stockUpdatePreservesReservationsAndRejectsOverReductionWithTypedPrefix() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        ProcessedRoomEventRepository processedRepo = mock(ProcessedRoomEventRepository.class);
        when(processedRepo.insertIgnoreReceipt(any(), any(), any())).thenReturn(1);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, mock(IBookingModifyService.class),
                processedRepo, mock(RoomInventoryTombstoneRepository.class),
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        UUID roomId = UUID.randomUUID();
        RoomAvailabilityEntity existing = RoomAvailabilityEntity.builder()
                .id(UUID.randomUUID()).roomId(roomId).totalNoOfRooms(10)
                .activeStatus(ActiveStatusEnums.ACTIVE).lastAppliedVersion(1L).build();
        AvailabilityEntity day = AvailabilityEntity.builder()
                .roomId(roomId).date(LocalDate.now().plusDays(1)).noOfRoomsLeft(3).build();

        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(existing));
        when(availRepo.findFutureByRoomIdForUpdate(eq(roomId), any(LocalDate.class))).thenReturn(List.of(day));

        service.changeAvailabilityStatus(RoomEventInterserviceDTO.builder()
                .eventId(UUID.randomUUID()).roomId(roomId).noOfRooms(8).roomVersion(2L)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE).build());
        assertEquals(8, existing.getTotalNoOfRooms());
        assertEquals(1, day.getNoOfRoomsLeft());

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service.changeAvailabilityStatus(
                RoomEventInterserviceDTO.builder().eventId(UUID.randomUUID()).roomId(roomId).noOfRooms(6)
                        .roomVersion(3L).roomActiveStatus(ActiveStatusEnums.ACTIVE).build()));
        assertTrue(ex.getMessage().startsWith("STOCK_CONFLICT:"));
    }

    @Test
    void refundWorkerReconcilesBeforeResubmittingAndNeverMarksPendingAsSucceeded() {
        RefundRepository refundRepo = mock(RefundRepository.class);
        BookingRepo bookingRepo = mock(BookingRepo.class);
        PaymentProvider provider = mock(PaymentProvider.class);
        AtomicInteger commits = new AtomicInteger();
        RefundService service = new RefundService(refundRepo, bookingRepo, provider, trackingTxManager(commits));

        UUID refundId = UUID.randomUUID();
        RefundEntity retrying = RefundEntity.builder()
                .id(refundId).bookingId(UUID.randomUUID()).bookingRoomId(UUID.randomUUID())
                .paymentId("pay_1").idempotencyKey("refund:1").refundAmount(BigDecimal.valueOf(500))
                .status("PENDING").retryCount(1).maxRetries(5).build();
        when(refundRepo.findById(refundId)).thenReturn(Optional.of(retrying));
        when(refundRepo.claimRefund(eq(refundId), any(UUID.class), any(), any())).thenReturn(1);
        // Provider already executed refund during earlier lost response -> must NOT call createRefundDetailed again (B02)
        when(provider.findRefundByIdempotencyKey("pay_1", "refund:1"))
                .thenReturn(Optional.of(new PaymentProvider.RefundResult("rfnd_1", "pending")));
        when(refundRepo.markOutcomeIfClaimMatches(eq(refundId), any(), any(), any(), any(), any(), anyInt())).thenReturn(1);

        service.dispatchSingleRefund(refundId);

        verify(provider, never()).createRefundDetailed(any(), anyLong(), any());
        verify(refundRepo).markOutcomeIfClaimMatches(eq(refundId), any(), eq("PROVIDER_PENDING"), eq("rfnd_1"), any(), any(), eq(2));

        // Now provider confirms 'processed' -> only now transitions to SUCCEEDED (B02)
        retrying.setProviderRefundId("rfnd_1");
        retrying.setStatus("PROVIDER_PENDING");
        when(provider.fetchRefund("pay_1", "rfnd_1"))
                .thenReturn(Optional.of(new PaymentProvider.RefundResult("rfnd_1", "processed")));
        service.dispatchSingleRefund(refundId);
        verify(refundRepo).markOutcomeIfClaimMatches(eq(refundId), any(), eq("SUCCEEDED"), eq("rfnd_1"), isNull(), isNull(), anyInt());
    }

    @Test
    void confirmPaymentRejectsAuthorizedOnlyAndCommitsRefundBeforeThrowingOnLateCapture() {
        BookingRepo bookingRepo = mock(BookingRepo.class);
        BookingRoomsRepo bookingRoomsRepo = mock(BookingRoomsRepo.class);
        PaymentAttemptRepository attemptRepo = mock(PaymentAttemptRepository.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        RoomInventoryTombstoneRepository tombstoneRepo = mock(RoomInventoryTombstoneRepository.class);
        RefundService refundService = mock(RefundService.class);
        PaymentProvider provider = mock(PaymentProvider.class);
        AtomicInteger commits = new AtomicInteger();

        PaymentService paymentService = new PaymentService(
                bookingRepo, bookingRoomsRepo, attemptRepo, roomAvailRepo, tombstoneRepo,
                refundService, provider, trackingTxManager(commits));

        UUID guestId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        BookingEntity expired = BookingEntity.builder()
                .id(bookingId).guestId(guestId).bookingStatus(BookingStatusEnums.RESERVED)
                .razorPayOrderId("order_1").totalPayableAmount(1000.0)
                .reservedUntil(Instant.now().minusSeconds(60)).build();
        when(bookingRepo.findById(bookingId)).thenReturn(Optional.of(expired));
        when(bookingRepo.findByIdForUpdate(bookingId)).thenReturn(Optional.of(expired));
        when(provider.verifySignature("order_1", "pay_1", "sig")).thenReturn(true);

        ConfirmPaymentReqDTO req = ConfirmPaymentReqDTO.builder()
                .razorpayOrderId("order_1").razorpayPaymentId("pay_1").razorpaySignature("sig").build();

        // Authorized-only MUST NOT confirm booking (B06)
        when(provider.fetchPayment("pay_1")).thenReturn(
                new PaymentProvider.ProviderPaymentDetails("pay_1", "order_1", 100000L, "INR", "authorized"));
        assertThrows(InvalidBookingException.class, () -> paymentService.confirmPayment(guestId, bookingId, req));

        // Captured payment on expired hold MUST COMMIT refund intent BEFORE throwing IllegalStateException (B06)
        when(provider.fetchPayment("pay_1")).thenReturn(
                new PaymentProvider.ProviderPaymentDetails("pay_1", "order_1", 100000L, "INR", "captured"));
        when(bookingRoomsRepo.findByBookingId(bookingId)).thenReturn(List.of());
        when(attemptRepo.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(PaymentAttemptEntity.builder().build()));

        assertThrows(IllegalStateException.class, () -> paymentService.confirmPayment(guestId, bookingId, req));
        assertEquals(1, commits.get()); // Transaction committed, NOT rolled back!
        verify(refundService).recordPendingRefund(eq(bookingId), eq(bookingId), eq("pay_1"), any(BigDecimal.class));
    }

    @Test
    void legacyHoldWithoutDeadlineRejectedForPayment() {
        BookingRepo bookingRepo = mock(BookingRepo.class);
        AtomicInteger commits = new AtomicInteger();
        PaymentService paymentService = new PaymentService(
                bookingRepo, mock(BookingRoomsRepo.class), mock(PaymentAttemptRepository.class),
                mock(RoomAvailabilityRepo.class), mock(RoomInventoryTombstoneRepository.class),
                mock(RefundService.class), mock(PaymentProvider.class), trackingTxManager(commits));

        UUID guestId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        when(bookingRepo.findByIdForUpdate(bookingId)).thenReturn(Optional.of(
                BookingEntity.builder().id(bookingId).guestId(guestId).bookingStatus(BookingStatusEnums.RESERVED)
                        .reservedUntil(null).createdAt(LocalDate.now().minusDays(2)).build()));
        assertThrows(IllegalStateException.class, () -> paymentService.proceedToPay(guestId, bookingId));
    }

    @Test
    void priceUtilDecimalPrecisionAndHistoryProjectionMatchExactly() {
        PriceUtil priceUtil = new PriceUtil();
        assertEquals(1000.07, priceUtil.calculateAccommodationCost(1, 1000.07, 1));
        assertEquals(50.00, priceUtil.calculateGstAmount(1000.07, 1000.07));
        // Previously double drift produced 1050.0700000000002 (B15)
        assertEquals(1050.07, priceUtil.calculateRoomTotalAmount(1, 1000.07, 1));
        assertEquals(18.0, priceUtil.calculateGstAmount(100.0, 8000.0));

        // BookingReadService projects stored decimal line amounts directly (B15)
        BookingViewRepo viewRepo = mock(BookingViewRepo.class);
        BookingViewEntity row = new BookingViewEntity(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), StayStatusEnums.UPCOMING, "P", "S", "C", "img",
                RoomTypeEnums.LUXURY, LocalDate.now(), LocalDate.now().plusDays(1), null, null,
                1, 0, 2, 0, "G", "999", "g@e.com", 1000.07, 5.0, 99.0,
                new BigDecimal("1000.07"), new BigDecimal("50.00"), new BigDecimal("1050.07"));
        when(viewRepo.findByUserIdAndStayStatus(any(), any(), any())).thenReturn(List.of(row));
        BookingReadService readService = new BookingReadService(viewRepo, new BookingReadMapper(), priceUtil);
        List<BookingReadDTO> list = readService.getMyBooking(UUID.randomUUID(), StayStatusEnums.UPCOMING, 10, 0);
        assertEquals(1050.07, list.get(0).getTotalPrice());
    }

    @Test
    void structuralValidationRunsBeforeHashingOrRemoteCallsAndZeroPriceRoomRejected() {
        IPropertyService propService = mock(IPropertyService.class);
        AtomicInteger commits = new AtomicInteger();
        BookingService bookingService = new BookingService(
                new HashMap<>(), mock(ContextMapper.class), mock(BookingResMapper.class),
                mock(PublishToRedis.class), propService, mock(IPriceService.class), new PriceUtil(),
                new BookingRequestValidator(), mock(BookingRepo.class), mock(BookingRoomsRepo.class),
                trackingTxManager(commits));

        // Oversized idempotency key -> 400 before remote call (B07)
        String longKey = "k".repeat(129);
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(
                UUID.randomUUID(), ReserveReqDTO.builder().propertyId(UUID.randomUUID()).rooms(List.of()).build(), longKey));

        // Null room element with idempotency key -> 400 before hashing or remote lookup (B12)
        ReserveReqDTO nullElem = ReserveReqDTO.builder()
                .propertyId(UUID.randomUUID()).rooms(Arrays.asList((ReserveRoomReqDTO) null)).build();
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(UUID.randomUUID(), nullElem, "key-1"));
        verifyNoInteractions(propService);

        // Zero-price active verified room rejected by Booking PropertyService (C07)
        UUID roomId = UUID.randomUUID();
        PropertyService realPropService = new PropertyService(mock(com.booking.booking.Gateway.IGateway.class));
        assertThrows(InvalidBookingException.class, () -> realPropService.validateAndGetRequestedRooms(
                new HashSet<>(List.of(roomId)),
                List.of(RoomResDTO.builder().roomId(roomId).activeStatusEnums(ActiveStatusEnums.ACTIVE)
                        .roomVerificationStatus(VerificationStatusEnums.VERIFIED).pricePerNight(0.0).build())));
    }

    @Test
    void reservesActualQuantityRecordsRepairTaskAndBoundsBulkCancelRelease() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        UUID roomId = UUID.randomUUID();
        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(
                RoomAvailabilityEntity.builder().roomId(roomId).totalNoOfRooms(5).activeStatus(ActiveStatusEnums.ACTIVE).build()));

        CheckAvailabilityAndReserveStep reserveStep = new CheckAvailabilityAndReserveStep(availRepo, roomAvailRepo);
        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = LocalDate.now().plusDays(4);
        when(availRepo.reserveInventory(roomId, checkIn, checkOut, 3)).thenReturn(3);

        HashMap<ContextEnums, Object> ctx = new HashMap<>();
        ctx.put(ContextEnums.roomId, roomId);
        ctx.put(ContextEnums.checkInDate, checkIn);
        ctx.put(ContextEnums.checkOutDate, checkOut);
        ctx.put(ContextEnums.noOfRooms, 3);
        assertTrue(reserveStep.execute(ctx));

        BookingRepo bookingRepo = mock(BookingRepo.class);
        BookingRoomsRepo bookingRoomsRepo = mock(BookingRoomsRepo.class);
        InventoryRepairTaskRepository repairRepo = mock(InventoryRepairTaskRepository.class);
        RoomInventoryTombstoneRepository tombstoneRepo = mock(RoomInventoryTombstoneRepository.class);
        UUID bookingId = UUID.randomUUID();
        when(bookingRepo.findByIdForUpdate(bookingId)).thenReturn(Optional.of(
                BookingEntity.builder().id(bookingId).bookingStatus(BookingStatusEnums.RESERVED).build()));
        when(bookingRoomsRepo.findByBookingId(bookingId)).thenReturn(List.of(
                BookingRoomsEntity.builder().bookingId(bookingId).roomId(roomId)
                        .checkInDate(checkIn).checkOutDate(checkOut).noOfRooms(3).build()));
        when(availRepo.releaseReservationBounded(roomId, checkIn, checkOut, 3, 5)).thenReturn(2);

        CancelBookingReservation cancelStep = new CancelBookingReservation(
                bookingRepo, bookingRoomsRepo, availRepo, tombstoneRepo, repairRepo, roomAvailRepo);
        HashMap<ContextEnums, Object> cancelCtx = new HashMap<>();
        cancelCtx.put(ContextEnums.bookingId, bookingId);
        assertTrue(cancelStep.execute(cancelCtx));
        verify(repairRepo).save(any(InventoryRepairTaskEntity.class));

        // Bulk cancel selects scalar IDs and reloads line FOR UPDATE (B04)
        BookingRoomsEntity upcoming = BookingRoomsEntity.builder().id(UUID.randomUUID()).bookingId(bookingId).roomId(roomId)
                .checkInDate(checkIn).checkOutDate(checkOut).noOfRooms(2).stayStatus(StayStatusEnums.UPCOMING).build();
        when(bookingRoomsRepo.findUpcomingBookingIdsByRoomId(roomId)).thenReturn(List.of(bookingId));
        when(bookingRoomsRepo.findByBookingIdAndRoomIdForUpdate(bookingId, roomId)).thenReturn(Optional.of(upcoming));
        when(availRepo.releaseReservationBounded(roomId, checkIn, checkOut, 2, 5)).thenReturn(3);
        BookingModifyingService modService = new BookingModifyingService(
                bookingRoomsRepo, bookingRepo, mock(IPriceService.class), availRepo,
                mock(RefundService.class), tombstoneRepo, repairRepo, roomAvailRepo);
        modService.cancelBookingByRoomId(roomId);
        verify(bookingRoomsRepo).findUpcomingBookingIdsByRoomId(roomId);
        verify(bookingRoomsRepo).findByBookingIdAndRoomIdForUpdate(bookingId, roomId);
        verify(availRepo).releaseReservationBounded(roomId, checkIn, checkOut, 2, 5);
    }

    @Test
    void refundServiceCapsAmountAndIsIdempotent() {
        RefundRepository refundRepo = mock(RefundRepository.class);
        BookingRepo bookingRepo = mock(BookingRepo.class);
        AtomicInteger commits = new AtomicInteger();
        RefundService service = new RefundService(refundRepo, bookingRepo, mock(PaymentProvider.class), trackingTxManager(commits));

        UUID bookingId = UUID.randomUUID();
        UUID lineId = UUID.randomUUID();
        when(refundRepo.findByIdempotencyKey("refund:" + lineId)).thenReturn(Optional.empty());
        when(bookingRepo.findById(bookingId)).thenReturn(Optional.of(
                BookingEntity.builder().id(bookingId).totalPayableAmount(1000.0).build()));
        when(refundRepo.sumActiveRefundsForBooking(bookingId)).thenReturn(BigDecimal.valueOf(700));
        when(refundRepo.save(any(RefundEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<RefundEntity> saved = service.recordPendingRefund(bookingId, lineId, "pay_1", BigDecimal.valueOf(500));
        assertTrue(saved.isPresent());
        assertEquals(0, saved.get().getRefundAmount().compareTo(BigDecimal.valueOf(300)));
    }
}
