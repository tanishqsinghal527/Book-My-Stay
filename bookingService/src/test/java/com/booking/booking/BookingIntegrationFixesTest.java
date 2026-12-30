package com.booking.booking;

import com.booking.booking.Controllers.AvailabilityController;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.RoomEventInterserviceDTO;
import com.booking.booking.DTO.RoomResDTO;
import com.booking.booking.Entities.*;
import com.booking.booking.Enums.*;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Gateway.IPropertyGateway;
import com.booking.booking.Repositories.*;
import com.booking.booking.Services.AvailabilityService.AvailabilityService;
import com.booking.booking.Services.AvailabilityService.RoomInventoryTxHelper;
import com.booking.booking.Services.BookingService.*;
import com.booking.booking.Services.BookingService.BookingSteps.CancelBookingReservation;
import com.booking.booking.Services.BookingService.BookingSteps.CheckAvailabilityAndReserveStep;
import com.booking.booking.Services.IPriceService;
import com.booking.booking.Util.PriceUtil;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestBody;
import retrofit2.http.GET;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BookingIntegrationFixesTest {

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
    void reactivatingRoomDoesNotCreateDuplicateInventory() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        IBookingModifyService modifyService = mock(IBookingModifyService.class);
        ProcessedRoomEventRepository processedRepo = mock(ProcessedRoomEventRepository.class);
        RoomInventoryTombstoneRepository tombstoneRepo = mock(RoomInventoryTombstoneRepository.class);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, modifyService, processedRepo, tombstoneRepo,
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        UUID roomId = UUID.randomUUID();
        RoomAvailabilityEntity existing = RoomAvailabilityEntity.builder()
                .id(UUID.randomUUID())
                .roomId(roomId)
                .totalNoOfRooms(5)
                .activeStatus(ActiveStatusEnums.INACTIVE)
                .lastAppliedVersion(1L)
                .build();
        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(existing));

        service.addRoomsForAvailability(RoomEventInterserviceDTO.builder()
                .roomId(roomId)
                .noOfRooms(5)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE)
                .roomVerificationStatus(VerificationStatusEnums.VERIFIED)
                .roomVersion(2L)
                .build());

        assertEquals(ActiveStatusEnums.ACTIVE, existing.getActiveStatus());
        assertEquals(2L, existing.getLastAppliedVersion());
        verify(roomAvailRepo).save(existing);
        verify(roomAvailRepo, never()).saveAndFlush(any());
    }

    @Test
    void outOfOrderEventsAfterDeleteAreIgnoredByTombstone() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        RoomInventoryTombstoneRepository tombstoneRepo = mock(RoomInventoryTombstoneRepository.class);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, mock(IBookingModifyService.class),
                mock(ProcessedRoomEventRepository.class), tombstoneRepo,
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        UUID roomId = UUID.randomUUID();
        when(tombstoneRepo.findById(roomId)).thenReturn(Optional.of(
                RoomInventoryTombstoneEntity.builder().roomId(roomId).lastVersion(3L).build()));

        // Late activate v1 and deactivate v2 must NOT resurrect deleted room v3
        service.addRoomsForAvailability(RoomEventInterserviceDTO.builder()
                .roomId(roomId).noOfRooms(5).roomVersion(1L)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE).roomVerificationStatus(VerificationStatusEnums.VERIFIED).build());
        service.changeAvailabilityStatus(RoomEventInterserviceDTO.builder()
                .roomId(roomId).noOfRooms(5).roomVersion(2L)
                .roomActiveStatus(ActiveStatusEnums.INACTIVE).build());

        verify(roomAvailRepo, never()).save(any());
        verify(roomAvailRepo, never()).saveAndFlush(any());
    }

    @Test
    void stockUpdatePreservesExistingReservationsAndRejectsOverReduction() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, mock(IBookingModifyService.class),
                mock(ProcessedRoomEventRepository.class), mock(RoomInventoryTombstoneRepository.class),
                mock(BookingRoomsRepo.class), mock(CancelBookingReservation.class));

        UUID roomId = UUID.randomUUID();
        RoomAvailabilityEntity existing = RoomAvailabilityEntity.builder()
                .id(UUID.randomUUID())
                .roomId(roomId)
                .totalNoOfRooms(10)
                .activeStatus(ActiveStatusEnums.ACTIVE)
                .lastAppliedVersion(1L)
                .build();
        AvailabilityEntity day = AvailabilityEntity.builder()
                .roomId(roomId)
                .date(LocalDate.now().plusDays(1))
                .noOfRoomsLeft(3)
                .build();

        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(existing));
        when(availRepo.findFutureByRoomIdForUpdate(eq(roomId), any(LocalDate.class))).thenReturn(List.of(day));

        service.changeAvailabilityStatus(RoomEventInterserviceDTO.builder()
                .roomId(roomId)
                .noOfRooms(8)
                .roomVersion(2L)
                .roomActiveStatus(ActiveStatusEnums.ACTIVE)
                .build());

        assertEquals(8, existing.getTotalNoOfRooms());
        assertEquals(1, day.getNoOfRoomsLeft());

        // Reducing below already-reserved count (7 reserved, trying stock=6) must fail with 409 Conflict
        assertThrows(IllegalStateException.class, () -> service.changeAvailabilityStatus(
                RoomEventInterserviceDTO.builder()
                        .roomId(roomId)
                        .noOfRooms(6)
                        .roomVersion(3L)
                        .roomActiveStatus(ActiveStatusEnums.ACTIVE)
                        .build()));
    }

    @Test
    void deleteRoomUsesRoomIdCancelsUnpaidHoldsAndRecordsTombstone() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        IBookingModifyService modifyService = mock(IBookingModifyService.class);
        RoomInventoryTombstoneRepository tombstoneRepo = mock(RoomInventoryTombstoneRepository.class);
        BookingRoomsRepo bookingRoomsRepo = mock(BookingRoomsRepo.class);
        CancelBookingReservation cancelStep = mock(CancelBookingReservation.class);
        AvailabilityService service = createAvailabilityService(
                availRepo, roomAvailRepo, modifyService, mock(ProcessedRoomEventRepository.class),
                tombstoneRepo, bookingRoomsRepo, cancelStep);

        UUID roomId = UUID.randomUUID();
        UUID reservedBookingId = UUID.randomUUID();
        when(roomAvailRepo.deleteByRoomId(roomId)).thenReturn(1);
        when(bookingRoomsRepo.findReservedBookingIdsByRoomId(roomId)).thenReturn(List.of(reservedBookingId));

        service.deleteRoomFromAvailability(RoomEventInterserviceDTO.builder().roomId(roomId).roomVersion(4L).build());

        verify(tombstoneRepo).save(any(RoomInventoryTombstoneEntity.class));
        verify(cancelStep).execute(any());
        verify(modifyService).cancelBookingByRoomId(roomId);
        verify(availRepo).deleteFutureByRoomId(eq(roomId), any(LocalDate.class));
        verify(roomAvailRepo).deleteByRoomId(roomId);
        verify(roomAvailRepo, never()).deleteById(any());
    }

    @Test
    void reservesAndReleasesActualQuantityAndRecordsRepairTaskOnMismatch() {
        AvailabilityRepo availRepo = mock(AvailabilityRepo.class);
        RoomAvailabilityRepo roomAvailRepo = mock(RoomAvailabilityRepo.class);
        UUID roomId = UUID.randomUUID();
        when(roomAvailRepo.findByRoomIdForUpdate(roomId)).thenReturn(Optional.of(
                RoomAvailabilityEntity.builder().roomId(roomId).activeStatus(ActiveStatusEnums.ACTIVE).build()));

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
        verify(availRepo).reserveInventory(roomId, checkIn, checkOut, 3);

        // CancelBookingReservation records repair task if released rows != expected nights (B11)
        BookingRepo bookingRepo = mock(BookingRepo.class);
        BookingRoomsRepo bookingRoomsRepo = mock(BookingRoomsRepo.class);
        InventoryRepairTaskRepository repairRepo = mock(InventoryRepairTaskRepository.class);
        UUID bookingId = UUID.randomUUID();
        when(bookingRepo.findByIdForUpdate(bookingId)).thenReturn(Optional.of(
                BookingEntity.builder().id(bookingId).bookingStatus(BookingStatusEnums.RESERVED).build()));
        when(bookingRoomsRepo.findByBookingId(bookingId)).thenReturn(List.of(
                BookingRoomsEntity.builder().bookingId(bookingId).roomId(roomId)
                        .checkInDate(checkIn).checkOutDate(checkOut).noOfRooms(3).build()));
        when(availRepo.releaseReservation(roomId, checkIn, checkOut, 3)).thenReturn(2); // 1 missing night!

        CancelBookingReservation cancelStep = new CancelBookingReservation(
                bookingRepo, bookingRoomsRepo, availRepo, mock(RoomInventoryTombstoneRepository.class), repairRepo);
        HashMap<ContextEnums, Object> cancelCtx = new HashMap<>();
        cancelCtx.put(ContextEnums.bookingId, bookingId);
        assertTrue(cancelStep.execute(cancelCtx));
        verify(repairRepo).save(any(InventoryRepairTaskEntity.class));

        // Check-in ownership compares UUID values; overdue checkout allowed; invalid transition throws 409 (B14)
        UUID hostId1 = UUID.randomUUID();
        UUID hostId2 = UUID.fromString(hostId1.toString());
        when(bookingRepo.findByIdForUpdate(bookingId)).thenReturn(Optional.of(
                BookingEntity.builder().id(bookingId).hostId(hostId1).build()));
        BookingRoomsEntity stay = BookingRoomsEntity.builder().bookingId(bookingId).roomId(roomId)
                .checkInDate(LocalDate.now()).checkOutDate(LocalDate.now().plusDays(2))
                .stayStatus(StayStatusEnums.UPCOMING).build();
        when(bookingRoomsRepo.findByBookingIdAndRoomId(bookingId, roomId)).thenReturn(Optional.of(stay));
        BookingModifyingService modService = new BookingModifyingService(
                bookingRoomsRepo, bookingRepo, mock(IPriceService.class), availRepo,
                mock(RefundService.class), mock(RoomInventoryTombstoneRepository.class), repairRepo);
        assertDoesNotThrow(() -> modService.checkIn(hostId2, bookingId, roomId));
        // Overdue checkout is allowed so stays cannot stay stuck in ONGOING (B14)
        stay.setCheckInDate(LocalDate.now().minusDays(3));
        stay.setCheckOutDate(LocalDate.now().minusDays(1));
        assertDoesNotThrow(() -> modService.checkOut(hostId2, bookingId, roomId));
        // Repeated checkout is idempotent; cancelled stay cannot check out (409)
        assertEquals("Already checked out", modService.checkOut(hostId2, bookingId, roomId));
        stay.setStayStatus(StayStatusEnums.CANCELLED);
        assertThrows(IllegalStateException.class, () -> modService.checkOut(hostId2, bookingId, roomId));

        // Price rounding avoids floating-point drift (B15)
        PriceUtil priceUtil = new PriceUtil();
        assertEquals(18.0, priceUtil.calculateGstAmount(100.0, 8000.0));
    }

    @Test
    void sharedValidatorEnforcesCapacityOverflowAndDates() {
        BookingRequestValidator validator = new BookingRequestValidator();
        RoomResDTO room = RoomResDTO.builder().roomId(UUID.randomUUID()).maxAdults(2).maxChildren(1).maxInfants(1).build();
        LocalDate today = LocalDate.now();
        assertThrows(InvalidBookingException.class, () ->
                validator.validateRoomStay(today.minusDays(1), today.plusDays(1), 1, 1, 0, 0, room, today));
        assertThrows(InvalidBookingException.class, () ->
                validator.validateRoomStay(today, today.plusDays(1), 1, 3, 0, 0, room, today));
        assertDoesNotThrow(() ->
                validator.validateRoomStay(today, today.plusDays(2), 2, 4, 2, 2, room, today));
    }

    @Test
    void refundServiceCapsAmountAndIsIdempotent() {
        RefundRepository refundRepo = mock(RefundRepository.class);
        BookingRepo bookingRepo = mock(BookingRepo.class);
        RefundService service = new RefundService(refundRepo, bookingRepo, mock(PaymentProvider.class));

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
