package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.*;
import com.booking.booking.DTO.ContextDTO.CreateBookingContextDTO;
import com.booking.booking.DTO.ContextDTO.CreateBookingRoomContextDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveResDTO;
import com.booking.booking.Enums.*;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Mapper.BookingResMapper;
import com.booking.booking.Mapper.ContextMapper;
import com.booking.booking.Services.BookingService.BookingSteps.IStep;
import com.booking.booking.Services.IPriceService;
import com.booking.booking.Services.IPropertyService;
import com.booking.booking.Services.Publisher.PublishToRedis;
import com.booking.booking.Util.IPriceUtil;
import com.booking.booking.Util.PriceUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService implements IBookingService {

    private final HashMap<BookingStepEnum, IStep> stepMap;
    private final ContextMapper contextMapper;
    private final BookingResMapper bookingResMapper;
    private final PublishToRedis publishToRedis;
    private final IPropertyService propertyService;
    private final IPriceService priceService;
    private final IPriceUtil priceUtil;

    @Transactional
    @Override
    public ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto) {
        if (dto == null || dto.getPropertyId() == null || dto.getRooms() == null || dto.getRooms().isEmpty()) {
            throw new InvalidBookingException("propertyId and at least one room are required");
        }
        PropertyResDTO property = propertyService.findPropertyById(dto.getPropertyId());
        if (dto.getHostId() != null && property.getHostId() != null && !property.getHostId().equals(dto.getHostId())) {
            throw new InvalidBookingException("Provided hostId does not match the property's owner");
        }

        HashSet<UUID> requestedRoomIds = new HashSet<>();
        for (ReserveRoomReqDTO room : dto.getRooms()) {
            if (room.getRoomId() == null) {
                throw new InvalidBookingException("roomId is required");
            }
            if (!requestedRoomIds.add(room.getRoomId())) {
                throw new InvalidBookingException("Duplicate roomId in booking request: " + room.getRoomId());
            }
        }
        HashMap<UUID, RoomResDTO> requestedRooms = propertyService.validateAndGetRequestedRooms(requestedRoomIds, property.getRooms());

        LocalDate today = LocalDate.now();
        for (ReserveRoomReqDTO roomReq : dto.getRooms()) {
            RoomResDTO room = requestedRooms.get(roomReq.getRoomId());
            validateRoomRequest(roomReq, room, today);
        }

        // Reserve in deterministic roomId order to prevent deadlocks
        List<ReserveRoomReqDTO> sortedRooms = new ArrayList<>(dto.getRooms());
        sortedRooms.sort(Comparator.comparing(ReserveRoomReqDTO::getRoomId));
        for (ReserveRoomReqDTO room : sortedRooms) {
            HashMap<ContextEnums, Object> context = new HashMap<>();
            context.put(ContextEnums.roomId, room.getRoomId());
            context.put(ContextEnums.checkInDate, room.getCheckInDate());
            context.put(ContextEnums.checkOutDate, room.getCheckOutDate());
            context.put(ContextEnums.noOfRooms, room.getNoOfRooms());
            IStep step1 = stepMap.get(BookingStepEnum.CheckAvailabilityAndReserveStep);
            boolean isReserved = step1.execute(context);
            if (!isReserved) {
                throw new InvalidBookingException("Insufficient availability for room " + room.getRoomId()
                        + " between " + room.getCheckInDate() + " and " + room.getCheckOutDate());
            }
        }

        HashMap<UUID, PriceDTO> priceMap = new HashMap<>();
        double totalAccommodationCost = 0;
        int totalNumberOfRooms = 0;
        double totalGstAmount = 0.0;
        for (ReserveRoomReqDTO roomReqDTO : dto.getRooms()) {
            RoomResDTO room = requestedRooms.get(roomReqDTO.getRoomId());
            long totalNights = ChronoUnit.DAYS.between(roomReqDTO.getCheckInDate(), roomReqDTO.getCheckOutDate());
            PriceDTO priceBreakdown = priceService.makePriceDTO(
                    roomReqDTO.getRoomId(),
                    room.getRoomType(),
                    roomReqDTO.getNoOfRooms(),
                    room.getPricePerNight(),
                    totalNights);
            totalAccommodationCost += priceBreakdown.getAccommodationCost();
            totalGstAmount += priceBreakdown.getGstAmount();
            totalNumberOfRooms += roomReqDTO.getNoOfRooms();
            priceMap.put(roomReqDTO.getRoomId(), priceBreakdown);
        }
        double totalPayableAmount = priceUtil.calculateTotalPayableAmount(totalAccommodationCost, totalGstAmount);
        double convenienceFee = priceUtil.getConvenienceFee();

        HashMap<ContextEnums, Object> context = new HashMap<>();
        // Always trust hostId from catalogueService rather than client input
        dto.setHostId(property.getHostId());
        CreateBookingContextDTO contextDTO = contextMapper.toCreateBookingContextDTO(dto, totalNumberOfRooms, totalPayableAmount, convenienceFee, guestId);
        context.put(ContextEnums.createBookingContextDTO, contextDTO);
        IStep step2 = stepMap.get(BookingStepEnum.CreateBooking);
        step2.execute(context);

        UUID bookingId = (UUID) context.get(ContextEnums.bookingId);
        List<CreateBookingRoomContextDTO> rooms = getBookingRoomContextDTO(dto.getRooms(), priceMap, requestedRooms, property, bookingId);
        context.put(ContextEnums.createBookingRoomContextDTO, rooms);
        context.put(ContextEnums.bookingId, bookingId);
        IStep step3 = stepMap.get(BookingStepEnum.CreateBookingRoomStep);
        step3.execute(context);

        scheduleCancellationAfterCommit(bookingId, guestId);
        return bookingResMapper.reserveResDTO(dto, priceMap, totalPayableAmount,
                bookingId, requestedRooms, dto.getRooms(), PriceUtil.convenienceFee);
    }

    private void validateRoomRequest(ReserveRoomReqDTO req, RoomResDTO room, LocalDate today) {
        if (req.getCheckInDate() == null || req.getCheckOutDate() == null) {
            throw new InvalidBookingException("checkInDate and checkOutDate are required");
        }
        if (req.getCheckInDate().isBefore(today)) {
            throw new InvalidBookingException("checkInDate cannot be in the past");
        }
        if (!req.getCheckOutDate().isAfter(req.getCheckInDate())) {
            throw new InvalidBookingException("checkOutDate must be after checkInDate");
        }
        if (req.getNoOfRooms() <= 0) {
            throw new InvalidBookingException("noOfRooms must be greater than 0");
        }
        if (req.getNoOfAdults() <= 0 || req.getNoOfChildren() < 0 || req.getNoOfInfants() < 0) {
            throw new InvalidBookingException("Guest counts are invalid");
        }
        if (req.getNoOfAdults() > room.getMaxAdults() * req.getNoOfRooms()
                || req.getNoOfChildren() > room.getMaxChildren() * req.getNoOfRooms()
                || req.getNoOfInfants() > room.getMaxInfants() * req.getNoOfRooms()) {
            throw new InvalidBookingException("Guest count exceeds capacity for room " + room.getRoomId());
        }
    }

    private void scheduleCancellationAfterCommit(UUID bookingId, UUID guestId) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        publishToRedis.publishToRedis(bookingId, guestId);
                    } catch (Exception e) {
                        log.error("Failed to publish delayed cancellation to Redis for bookingId {}", bookingId, e);
                    }
                }
            });
        } else {
            publishToRedis.publishToRedis(bookingId, guestId);
        }
    }

    @Override
    @Transactional
    public String cancelBookingReservation(UUID bookingId) {
        HashMap<ContextEnums, Object> map = new HashMap<>();
        map.put(ContextEnums.bookingId, bookingId);
        IStep step = stepMap.get(BookingStepEnum.CancelBookingReservation);
        boolean result = step.execute(map);
        if (!result) {
            return "Booking is not in reserved state, so can't cancel reservation";
        }
        return "Booking reservation cancelled successfully";
    }

    private List<CreateBookingRoomContextDTO> getBookingRoomContextDTO(
            List<ReserveRoomReqDTO> roomReqDTOS,
            HashMap<UUID, PriceDTO> priceMap,
            HashMap<UUID, RoomResDTO> roomMap,
            PropertyResDTO property,
            UUID bookingId) {
        List<CreateBookingRoomContextDTO> rooms = new ArrayList<>();
        for (ReserveRoomReqDTO roomReqDTO : roomReqDTOS) {
            RoomResDTO room = roomMap.get(roomReqDTO.getRoomId());
            PriceDTO priceDTO = priceMap.get(roomReqDTO.getRoomId());
            CreateBookingRoomContextDTO dto1 = contextMapper.toCreateBookingRoomContextDTO(
                    roomReqDTO, bookingId, room, property, priceDTO.getGstPercentage());
            rooms.add(dto1);
        }
        return rooms;
    }
}