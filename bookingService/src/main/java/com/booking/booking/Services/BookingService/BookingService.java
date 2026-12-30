package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.*;
import com.booking.booking.DTO.ContextDTO.CreateBookingContextDTO;
import com.booking.booking.DTO.ContextDTO.CreateBookingRoomContextDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveResDTO;
import com.booking.booking.Entities.BookingEntity;
import com.booking.booking.Entities.BookingRoomsEntity;
import com.booking.booking.Enums.*;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Mapper.BookingResMapper;
import com.booking.booking.Mapper.ContextMapper;
import com.booking.booking.Repositories.BookingRepo;
import com.booking.booking.Repositories.BookingRoomsRepo;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService implements IBookingService {

    private static final Duration HOLD_DURATION = Duration.ofMinutes(10);

    private final HashMap<BookingStepEnum, IStep> stepMap;
    private final ContextMapper contextMapper;
    private final BookingResMapper bookingResMapper;
    private final PublishToRedis publishToRedis;
    private final IPropertyService propertyService;
    private final IPriceService priceService;
    private final IPriceUtil priceUtil;
    private final BookingRequestValidator requestValidator;
    private final BookingRepo bookingRepo;
    private final BookingRoomsRepo bookingRoomsRepo;

    @Override
    @Transactional
    public ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto) {
        return createBooking(guestId, dto, null);
    }

    @Override
    @Transactional
    public ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto, String idempotencyKey) {
        if (dto == null || dto.getPropertyId() == null || dto.getRooms() == null || dto.getRooms().isEmpty()) {
            throw new InvalidBookingException("propertyId and at least one room are required");
        }
        String normalizedKey = (idempotencyKey != null && !idempotencyKey.isBlank()) ? idempotencyKey.trim() : null;
        String fingerprint = normalizedKey != null ? computeFingerprint(dto) : null;

        // Replay protection for retried create requests (B07)
        if (normalizedKey != null) {
            Optional<BookingEntity> existingOpt = bookingRepo.findByGuestIdAndIdempotencyKey(guestId, normalizedKey);
            if (existingOpt.isPresent()) {
                BookingEntity existing = existingOpt.get();
                if (!Objects.equals(existing.getRequestFingerprint(), fingerprint)) {
                    throw new IllegalStateException("Idempotency key already used with a different booking request");
                }
                return rebuildResponse(existing);
            }
        }

        PropertyResDTO property = propertyService.findPropertyById(dto.getPropertyId());
        if (dto.getHostId() != null && property.getHostId() != null && !property.getHostId().equals(dto.getHostId())) {
            throw new InvalidBookingException("Provided hostId does not match the property's owner");
        }

        HashSet<UUID> requestedRoomIds = new HashSet<>();
        for (ReserveRoomReqDTO room : dto.getRooms()) {
            if (room == null || room.getRoomId() == null) {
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
            requestValidator.validateRoomStay(
                    roomReq.getCheckInDate(), roomReq.getCheckOutDate(), roomReq.getNoOfRooms(),
                    roomReq.getNoOfAdults(), roomReq.getNoOfChildren(), roomReq.getNoOfInfants(), room, today);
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
        BigDecimal totalAccommodationCost = BigDecimal.ZERO;
        BigDecimal totalGstAmount = BigDecimal.ZERO;
        int totalNumberOfRooms = 0;
        for (ReserveRoomReqDTO roomReqDTO : dto.getRooms()) {
            RoomResDTO room = requestedRooms.get(roomReqDTO.getRoomId());
            long totalNights = ChronoUnit.DAYS.between(roomReqDTO.getCheckInDate(), roomReqDTO.getCheckOutDate());
            PriceDTO priceBreakdown = priceService.makePriceDTO(
                    roomReqDTO.getRoomId(), room.getRoomType(), roomReqDTO.getNoOfRooms(),
                    room.getPricePerNight(), totalNights);
            totalAccommodationCost = totalAccommodationCost.add(BigDecimal.valueOf(priceBreakdown.getAccommodationCost()));
            totalGstAmount = totalGstAmount.add(BigDecimal.valueOf(priceBreakdown.getGstAmount()));
            totalNumberOfRooms += roomReqDTO.getNoOfRooms();
            priceMap.put(roomReqDTO.getRoomId(), priceBreakdown);
        }
        double totalPayableAmount = priceUtil.calculateTotalPayableAmount(
                totalAccommodationCost.setScale(2, RoundingMode.HALF_UP).doubleValue(),
                totalGstAmount.setScale(2, RoundingMode.HALF_UP).doubleValue());
        double convenienceFee = priceUtil.getConvenienceFee();

        HashMap<ContextEnums, Object> context = new HashMap<>();
        dto.setHostId(property.getHostId());
        CreateBookingContextDTO contextDTO = contextMapper.toCreateBookingContextDTO(dto, totalNumberOfRooms, totalPayableAmount, convenienceFee, guestId);
        context.put(ContextEnums.createBookingContextDTO, contextDTO);
        IStep step2 = stepMap.get(BookingStepEnum.CreateBooking);
        step2.execute(context);

        UUID bookingId = (UUID) context.get(ContextEnums.bookingId);
        // Persist UTC hold expiry and idempotency metadata atomically with reservation (B01, B07)
        Instant reservedUntil = Instant.now().plus(HOLD_DURATION);
        bookingRepo.findById(bookingId).ifPresent(b -> {
            b.setReservedUntil(reservedUntil);
            b.setIdempotencyKey(normalizedKey);
            b.setRequestFingerprint(fingerprint);
            bookingRepo.save(b);
        });

        List<CreateBookingRoomContextDTO> rooms = getBookingRoomContextDTO(dto.getRooms(), priceMap, requestedRooms, property, bookingId);
        context.put(ContextEnums.createBookingRoomContextDTO, rooms);
        context.put(ContextEnums.bookingId, bookingId);
        IStep step3 = stepMap.get(BookingStepEnum.CreateBookingRoomStep);
        step3.execute(context);

        // Persist exact BigDecimal line amounts for consistent refund/reporting reconciliation (B15)
        List<BookingRoomsEntity> savedRooms = bookingRoomsRepo.findByBookingId(bookingId);
        for (BookingRoomsEntity savedRoom : savedRooms) {
            PriceDTO p = priceMap.get(savedRoom.getRoomId());
            if (p != null) {
                savedRoom.setLineAccommodationAmount(BigDecimal.valueOf(p.getAccommodationCost()).setScale(2, RoundingMode.HALF_UP));
                savedRoom.setLineGstAmount(BigDecimal.valueOf(p.getGstAmount()).setScale(2, RoundingMode.HALF_UP));
                savedRoom.setLineTotalAmount(BigDecimal.valueOf(p.getRoomTotalAmount()).setScale(2, RoundingMode.HALF_UP));
            }
        }
        if (!savedRooms.isEmpty()) {
            bookingRoomsRepo.saveAll(savedRooms);
        }

        scheduleCancellationAfterCommit(bookingId, guestId);
        return bookingResMapper.reserveResDTO(dto, priceMap, totalPayableAmount,
                bookingId, requestedRooms, dto.getRooms(), PriceUtil.convenienceFee);
    }

    private ReserveResDTO rebuildResponse(BookingEntity existing) {
        List<BookingRoomsEntity> lines = bookingRoomsRepo.findByBookingId(existing.getId());
        BigDecimal totalAcc = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        List<PriceDTO> prices = new ArrayList<>();
        List<com.booking.booking.DTO.ReserveResDTO.ReserveRoomResDTO> roomRes = new ArrayList<>();
        for (BookingRoomsEntity line : lines) {
            long nights = ChronoUnit.DAYS.between(line.getCheckInDate(), line.getCheckOutDate());
            PriceDTO p = priceService.makePriceDTO(line.getRoomId(), line.getRoomType(),
                    line.getNoOfRooms(), line.getPricePerNight(), nights);
            prices.add(p);
            totalAcc = totalAcc.add(BigDecimal.valueOf(p.getAccommodationCost()));
            totalGst = totalGst.add(BigDecimal.valueOf(p.getGstAmount()));
            roomRes.add(com.booking.booking.DTO.ReserveResDTO.ReserveRoomResDTO.builder()
                    .roomId(line.getRoomId())
                    .roomType(line.getRoomType())
                    .checkInDate(line.getCheckInDate())
                    .checkOutDate(line.getCheckOutDate())
                    .noOfRooms(line.getNoOfRooms())
                    .noOfAdults(line.getNoOfAdults())
                    .noOfChildren(line.getNoOfChildren())
                    .noOfInfants(line.getNoOfInfants())
                    .guestName(line.getGuestName())
                    .guestContactNumber(line.getGuestContactNumber())
                    .guestEmail(line.getGuestEmailId())
                    .build());
        }
        return ReserveResDTO.builder()
                .bookingId(existing.getId())
                .propertyId(existing.getPropertyId())
                .rooms(roomRes)
                .price(prices)
                .totalAccommodationCost(totalAcc.setScale(2, RoundingMode.HALF_UP).doubleValue())
                .totalGstAmount(totalGst.setScale(2, RoundingMode.HALF_UP).doubleValue())
                .convenienceFee(existing.getConvenienceFee())
                .totalPayableAmount(existing.getTotalPayableAmount())
                .build();
    }

    private String computeFingerprint(ReserveReqDTO dto) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(dto.getPropertyId()).append('|');
            List<ReserveRoomReqDTO> sorted = new ArrayList<>(dto.getRooms());
            sorted.sort(Comparator.comparing(r -> r.getRoomId() != null ? r.getRoomId().toString() : ""));
            for (ReserveRoomReqDTO r : sorted) {
                sb.append(r.getRoomId()).append(':')
                        .append(r.getCheckInDate()).append(':')
                        .append(r.getCheckOutDate()).append(':')
                        .append(r.getNoOfRooms()).append(':')
                        .append(r.getNoOfAdults()).append(':')
                        .append(r.getNoOfChildren()).append(':')
                        .append(r.getNoOfInfants()).append(';');
            }
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute request fingerprint", e);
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
                        log.error("Failed to publish delayed cancellation to Redis for bookingId {}; DB expiry sweeper will handle it", bookingId, e);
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