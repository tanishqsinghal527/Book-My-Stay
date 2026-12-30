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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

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
    private final PlatformTransactionManager transactionManager;

    @Override
    public ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto) {
        return createBooking(guestId, dto, null);
    }

    @Override
    public ReserveResDTO createBooking(UUID guestId, ReserveReqDTO dto, String idempotencyKey) {
        // Validate idempotency key and full structure BEFORE hashing or remote Catalogue calls (B07, B12)
        String normalizedKey = requestValidator.normalizeAndValidateIdempotencyKey(idempotencyKey);
        HashSet<UUID> requestedRoomIds = new HashSet<>(requestValidator.validateCreateStructure(dto));
        String fingerprint = normalizedKey != null ? computeFingerprint(dto) : null;

        if (normalizedKey != null) {
            Optional<BookingEntity> existingOpt = bookingRepo.findByGuestIdAndIdempotencyKey(guestId, normalizedKey);
            if (existingOpt.isPresent()) {
                return verifyAndReplay(existingOpt.get(), fingerprint);
            }
        }

        // Fetch and validate property & rooms before opening DB write lock
        PropertyResDTO property = propertyService.findPropertyById(dto.getPropertyId());
        if (dto.getHostId() != null && property.getHostId() != null && !property.getHostId().equals(dto.getHostId())) {
            throw new InvalidBookingException("Provided hostId does not match the property's owner");
        }
        HashMap<UUID, RoomResDTO> requestedRooms = propertyService.validateAndGetRequestedRooms(requestedRoomIds, property.getRooms());
        LocalDate today = LocalDate.now();
        for (ReserveRoomReqDTO roomReq : dto.getRooms()) {
            RoomResDTO room = requestedRooms.get(roomReq.getRoomId());
            requestValidator.validateRoomStay(
                    roomReq.getCheckInDate(), roomReq.getCheckOutDate(), roomReq.getNoOfRooms(),
                    roomReq.getNoOfAdults(), roomReq.getNoOfChildren(), roomReq.getNoOfInfants(), room, today);
        }

        try {
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            return tx.execute(status -> executeCreateBookingTx(guestId, dto, normalizedKey, fingerprint, property, requestedRooms));
        } catch (DataIntegrityViolationException dup) {
            if (normalizedKey == null) {
                throw dup;
            }
            // Recover concurrent keyed retry in a brand-new clean transaction (B07)
            TransactionTemplate fresh = new TransactionTemplate(transactionManager);
            fresh.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            BookingEntity winner = fresh.execute(s -> bookingRepo.findByGuestIdAndIdempotencyKey(guestId, normalizedKey).orElse(null));
            if (winner != null) {
                return verifyAndReplay(winner, fingerprint);
            }
            throw dup;
        }
    }

    private ReserveResDTO verifyAndReplay(BookingEntity existing, String fingerprint) {
        if (!Objects.equals(existing.getRequestFingerprint(), fingerprint)) {
            throw new IllegalStateException("Idempotency key already used with a different booking request");
        }
        return rebuildResponse(existing);
    }

    private ReserveResDTO executeCreateBookingTx(
            UUID guestId,
            ReserveReqDTO dto,
            String normalizedKey,
            String fingerprint,
            PropertyResDTO property,
            HashMap<UUID, RoomResDTO> requestedRooms) {
        // Compute pricing before writing rows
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

        // Claim booking row (and unique guest_id + idempotency_key) BEFORE decrementing inventory (B07)
        HashMap<ContextEnums, Object> context = new HashMap<>();
        dto.setHostId(property.getHostId());
        CreateBookingContextDTO contextDTO = contextMapper.toCreateBookingContextDTO(dto, totalNumberOfRooms, totalPayableAmount, convenienceFee, guestId);
        context.put(ContextEnums.createBookingContextDTO, contextDTO);
        IStep step2 = stepMap.get(BookingStepEnum.CreateBooking);
        step2.execute(context);

        UUID bookingId = (UUID) context.get(ContextEnums.bookingId);
        Instant reservedUntil = Instant.now().plus(HOLD_DURATION);
        BookingEntity booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new IllegalStateException("Newly created booking missing: " + bookingId));
        booking.setReservedUntil(reservedUntil);
        booking.setIdempotencyKey(normalizedKey);
        booking.setRequestFingerprint(fingerprint);
        bookingRepo.saveAndFlush(booking);

        // Reserve inventory in deterministic roomId order to prevent deadlocks (B10)
        List<ReserveRoomReqDTO> sortedRooms = new ArrayList<>(dto.getRooms());
        sortedRooms.sort(Comparator.comparing(ReserveRoomReqDTO::getRoomId));
        for (ReserveRoomReqDTO room : sortedRooms) {
            HashMap<ContextEnums, Object> reserveCtx = new HashMap<>();
            reserveCtx.put(ContextEnums.roomId, room.getRoomId());
            reserveCtx.put(ContextEnums.checkInDate, room.getCheckInDate());
            reserveCtx.put(ContextEnums.checkOutDate, room.getCheckOutDate());
            reserveCtx.put(ContextEnums.noOfRooms, room.getNoOfRooms());
            IStep step1 = stepMap.get(BookingStepEnum.CheckAvailabilityAndReserveStep);
            boolean isReserved = step1.execute(reserveCtx);
            if (!isReserved) {
                throw new InvalidBookingException("Insufficient availability for room " + room.getRoomId()
                        + " between " + room.getCheckInDate() + " and " + room.getCheckOutDate());
            }
        }

        List<CreateBookingRoomContextDTO> rooms = getBookingRoomContextDTO(dto.getRooms(), priceMap, requestedRooms, property, bookingId);
        context.put(ContextEnums.createBookingRoomContextDTO, rooms);
        context.put(ContextEnums.bookingId, bookingId);
        IStep step3 = stepMap.get(BookingStepEnum.CreateBookingRoomStep);
        step3.execute(context);

        // Persist exact BigDecimal line amounts for consistent replay/history/refund reconciliation (B15)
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
            BigDecimal acc = line.getLineAccommodationAmount() != null
                    ? line.getLineAccommodationAmount().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(priceUtil.calculateAccommodationCost(line.getNoOfRooms(), line.getPricePerNight(), nights));
            BigDecimal gst = line.getLineGstAmount() != null
                    ? line.getLineGstAmount().setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(priceUtil.calculateGstAmountUsingCustomGst(acc.doubleValue(), line.getGst()));
            BigDecimal lineTotal = line.getLineTotalAmount() != null
                    ? line.getLineTotalAmount().setScale(2, RoundingMode.HALF_UP)
                    : acc.add(gst).setScale(2, RoundingMode.HALF_UP);
            prices.add(PriceDTO.builder()
                    .roomId(line.getRoomId())
                    .roomType(line.getRoomType())
                    .noOfRooms(line.getNoOfRooms())
                    .totalNights(nights)
                    .pricePerNight(line.getPricePerNight())
                    .accommodationCost(acc.doubleValue())
                    .gstPercentage(line.getGst())
                    .gstAmount(gst.doubleValue())
                    .roomTotalAmount(lineTotal.doubleValue())
                    .build());
            totalAcc = totalAcc.add(acc);
            totalGst = totalGst.add(gst);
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

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    String computeFingerprint(ReserveReqDTO dto) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(dto.getPropertyId()).append('|')
                    .append(dto.getHostId() != null ? dto.getHostId() : "").append('|');
            List<ReserveRoomReqDTO> sorted = new ArrayList<>(dto.getRooms());
            sorted.sort(Comparator.comparing(r -> r.getRoomId().toString()));
            for (ReserveRoomReqDTO r : sorted) {
                sb.append(r.getRoomId()).append(':')
                        .append(r.getCheckInDate()).append(':')
                        .append(r.getCheckOutDate()).append(':')
                        .append(r.getNoOfRooms()).append(':')
                        .append(r.getNoOfAdults()).append(':')
                        .append(r.getNoOfChildren()).append(':')
                        .append(r.getNoOfInfants()).append(':')
                        .append(safe(r.getGuestName())).append(':')
                        .append(safe(r.getGuestContactNumber())).append(':')
                        .append(safe(r.getGuestEmail()).toLowerCase(Locale.ROOT)).append(';');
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
