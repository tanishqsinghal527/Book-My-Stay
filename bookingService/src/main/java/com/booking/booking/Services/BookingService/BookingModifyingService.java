package com.booking.booking.Services.BookingService;

import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Entities.InventoryRepairTaskEntity;
import com.booking.booking.Entities.RoomAvailabilityEntity;
import com.booking.booking.Entities.RoomInventoryTombstoneEntity;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Exceptions.AccessDeniedException;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Exceptions.NotFoundException;
import com.booking.booking.Repositories.*;
import com.booking.booking.Services.IPriceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class BookingModifyingService implements IBookingModifyService {

    private final BookingRoomsRepo bookingRoomsRepo;
    private final BookingRepo bookingRepo;
    private final IPriceService priceService;
    private final AvailabilityRepo availabilityRepo;
    private final RefundService refundService;
    private final RoomInventoryTombstoneRepository tombstoneRepo;
    private final InventoryRepairTaskRepository repairTaskRepo;
    private final RoomAvailabilityRepo roomAvailabilityRepo;

    @Override
    @Transactional
    public String checkIn(UUID hostId, UUID bookingId, UUID roomId) {
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " not found"));
        if (!Objects.equals(booking.getHostId(), hostId)) {
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRoom = bookingRoomsRepo.findByBookingIdAndRoomId(bookingId, roomId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " and roomId: " + roomId + " not found"));
        if (bookingRoom.getStayStatus() == StayStatusEnums.ONGOING) {
            return "Already checked in";
        }
        if (bookingRoom.getStayStatus() == StayStatusEnums.CANCELLED) {
            throw new IllegalStateException("Cannot check in to a cancelled booking");
        }
        if (bookingRoom.getStayStatus() != StayStatusEnums.UPCOMING) {
            throw new IllegalStateException("Only confirmed upcoming bookings can be checked in");
        }
        LocalDate checkInDate = bookingRoom.getCheckInDate();
        LocalDate checkOutDate = bookingRoom.getCheckOutDate();
        LocalDate today = LocalDate.now();
        if (today.isBefore(checkInDate) || !today.isBefore(checkOutDate)) {
            throw new InvalidBookingException("can't checkIn before the actual checkInDate or on/after the checkOutDate");
        }
        bookingRoom.setStayStatus(StayStatusEnums.ONGOING);
        bookingRoomsRepo.save(bookingRoom);
        return "CheckIn successfully. Enjoy Your stay!!";
    }

    @Override
    @Transactional
    public String checkOut(UUID hostId, UUID bookingId, UUID roomId) {
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " not found"));
        if (!Objects.equals(booking.getHostId(), hostId)) {
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRoom = bookingRoomsRepo.findByBookingIdAndRoomId(bookingId, roomId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " and roomId: " + roomId + " not found"));
        if (bookingRoom.getStayStatus() == StayStatusEnums.COMPLETED) {
            return "Already checked out";
        }
        if (bookingRoom.getStayStatus() != StayStatusEnums.ONGOING) {
            throw new IllegalStateException("Only checked in bookings can be checked out");
        }
        LocalDate checkInDate = bookingRoom.getCheckInDate();
        LocalDate today = LocalDate.now();
        // Allow overdue check-out so stays never get stuck in ONGOING permanently (B14)
        if (today.isBefore(checkInDate)) {
            throw new InvalidBookingException("can't checkOut before the checkInDate");
        }
        bookingRoom.setStayStatus(StayStatusEnums.COMPLETED);
        bookingRoomsRepo.save(bookingRoom);
        return "CheckOut successfully. Hope you enjoy your stay!!";
    }

    @Override
    @Transactional
    public String cancelRoomByGuest(UUID guestId, UUID bookingId, UUID roomId) {
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " not found"));
        if (!Objects.equals(booking.getGuestId(), guestId)) {
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRooms = bookingRoomsRepo.findByBookingIdAndRoomId(bookingId, roomId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " and roomId: " + roomId + " not found"));
        return cancelRoom(booking, bookingRooms);
    }

    @Override
    @Transactional
    public String cancelRoomByHost(UUID hostId, UUID bookingId, UUID roomId) {
        BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " not found"));
        if (!Objects.equals(booking.getHostId(), hostId)) {
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
        BookingRoomsEntity bookingRooms = bookingRoomsRepo.findByBookingIdAndRoomId(bookingId, roomId)
                .orElseThrow(() -> new NotFoundException("booked room with booking id: " + bookingId + " and roomId: " + roomId + " not found"));
        return cancelRoom(booking, bookingRooms);
    }

    private String cancelRoom(BookingEntity booking, BookingRoomsEntity bookingRooms) {
        if (bookingRooms.getStayStatus() == StayStatusEnums.CANCELLED) {
            return "booking already cancelled";
        }
        if (bookingRooms.getStayStatus() != StayStatusEnums.UPCOMING) {
            throw new IllegalStateException("Only upcoming bookings can be cancelled (current=" + bookingRooms.getStayStatus() + ")");
        }
        bookingRooms.setStayStatus(StayStatusEnums.CANCELLED);
        int noOfRooms = bookingRooms.getNoOfRooms();
        long totalNights = ChronoUnit.DAYS.between(bookingRooms.getCheckInDate(), bookingRooms.getCheckOutDate());
        BigDecimal refundAmount = bookingRooms.getLineTotalAmount() != null
                ? bookingRooms.getLineTotalAmount()
                : BigDecimal.valueOf(priceService.calculateRefundAmount(
                        noOfRooms, bookingRooms.getPricePerNight(), totalNights, bookingRooms.getGst()))
                .setScale(2, RoundingMode.HALF_UP);
        bookingRoomsRepo.save(bookingRooms);

        // Persist durable refund obligation atomically with cancellation (B02)
        if (booking != null && booking.getRazorPayPaymentId() != null) {
            refundService.recordPendingRefund(
                    booking.getId(), bookingRooms.getId(), booking.getRazorPayPaymentId(), refundAmount);
        }

        // Release inventory unless room is retired/tombstoned; record repair task on mismatch (B11)
        boolean isDeleted = tombstoneRepo.findById(bookingRooms.getRoomId())
                .map(RoomInventoryTombstoneEntity::isDeleted)
                .orElse(false);
        if (noOfRooms <= 0 || totalNights <= 0) {
            repairTaskRepo.save(InventoryRepairTaskEntity.builder()
                    .bookingId(bookingRooms.getBookingId())
                    .roomId(bookingRooms.getRoomId())
                    .checkInDate(bookingRooms.getCheckInDate())
                    .checkOutDate(bookingRooms.getCheckOutDate())
                    .expectedNights(totalNights)
                    .updatedNights(0)
                    .quantity(noOfRooms)
                    .reason("Corrupt booking quantity or date range during cancellation")
                    .build());
        } else if (!isDeleted) {
            Optional<RoomAvailabilityEntity> masterOpt = roomAvailabilityRepo.findByRoomIdForUpdate(bookingRooms.getRoomId());
            int updated = masterOpt.isPresent()
                    ? availabilityRepo.releaseReservationBounded(
                            bookingRooms.getRoomId(), bookingRooms.getCheckInDate(), bookingRooms.getCheckOutDate(),
                            noOfRooms, masterOpt.get().getTotalNoOfRooms())
                    : availabilityRepo.releaseReservation(
                            bookingRooms.getRoomId(), bookingRooms.getCheckInDate(), bookingRooms.getCheckOutDate(), noOfRooms);
            if (updated != totalNights) {
                repairTaskRepo.save(InventoryRepairTaskEntity.builder()
                        .bookingId(bookingRooms.getBookingId())
                        .roomId(bookingRooms.getRoomId())
                        .checkInDate(bookingRooms.getCheckInDate())
                        .checkOutDate(bookingRooms.getCheckOutDate())
                        .expectedNights(totalNights)
                        .updatedNights(updated)
                        .quantity(noOfRooms)
                        .reason("Partial inventory release mismatch during paid booking cancellation")
                        .build());
            }
        }
        log.info("Cancelled bookingRoom {} (roomId={}), refundAmount={}", bookingRooms.getId(), bookingRooms.getRoomId(), refundAmount);
        return "Cancelled Successfully";
    }

    @Override
    @Transactional
    public void cancelBookingByRoomId(UUID roomId) {
        // Select scalar IDs first so stale managed entities cannot survive concurrent check-in/cancel (B04)
        List<UUID> bookingIds = bookingRoomsRepo.findUpcomingBookingIdsByRoomId(roomId);
        if (bookingIds.isEmpty()) {
            return;
        }
        // Lock room master first to match PaymentService lock order (B03, B04)
        roomAvailabilityRepo.findByRoomIdForUpdate(roomId);
        Set<UUID> sortedIds = new TreeSet<>(bookingIds);
        for (UUID bookingId : sortedIds) {
            BookingEntity booking = bookingRepo.findByIdForUpdate(bookingId).orElse(null);
            if (booking == null) {
                continue;
            }
            BookingRoomsEntity reloaded = bookingRoomsRepo.findByBookingIdAndRoomIdForUpdate(bookingId, roomId).orElse(null);
            if (reloaded != null && reloaded.getStayStatus() == StayStatusEnums.UPCOMING) {
                cancelRoom(booking, reloaded);
            }
        }
    }
}
