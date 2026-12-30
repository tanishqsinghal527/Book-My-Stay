package com.booking.booking.Services;

import com.booking.booking.DTO.*;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Exceptions.InvalidBookingException;
import com.booking.booking.Services.BookingService.BookingRequestValidator;
import com.booking.booking.Util.IPriceUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PriceService implements IPriceService {

    private final IPriceUtil priceUtil;
    private final IPropertyService propertyService;
    private final BookingRequestValidator requestValidator;

    @Override
    public PriceCalculationResDTO calculateBookingPrice(PriceCalculationReqDTO dto) {
        if (dto == null || dto.getPropertyId() == null || dto.getRooms() == null || dto.getRooms().isEmpty()) {
            throw new InvalidBookingException("propertyId and at least one room are required");
        }
        HashSet<UUID> requestedRoomIds = new HashSet<>();
        for (RoomPriceCalculationReqDTO room : dto.getRooms()) {
            if (room == null || room.getRoomId() == null) {
                throw new InvalidBookingException("roomId is required");
            }
            if (!requestedRoomIds.add(room.getRoomId())) {
                throw new InvalidBookingException("Duplicate roomId in price calculation request: " + room.getRoomId());
            }
        }
        PropertyResDTO property = propertyService.findPropertyById(dto.getPropertyId());
        HashMap<UUID, RoomResDTO> validatedRoomsMap = propertyService.validateAndGetRequestedRooms(requestedRoomIds, property.getRooms());
        List<PriceDTO> priceDetails = new ArrayList<>();
        BigDecimal totalAccommodationCost = BigDecimal.ZERO;
        BigDecimal totalGstAmount = BigDecimal.ZERO;
        LocalDate today = LocalDate.now();
        for (RoomPriceCalculationReqDTO requestedRooms : dto.getRooms()) {
            RoomResDTO room = validatedRoomsMap.get(requestedRooms.getRoomId());
            requestValidator.validateRoomStay(
                    requestedRooms.getCheckInDate(), requestedRooms.getCheckOutDate(),
                    requestedRooms.getNoOfRooms(), requestedRooms.getNoOfAdults(),
                    requestedRooms.getNoOfChildren(), requestedRooms.getNoOfInfants(),
                    room, today);
            long totalNights = ChronoUnit.DAYS.between(requestedRooms.getCheckInDate(), requestedRooms.getCheckOutDate());
            PriceDTO priceBreakdown = makePriceDTO(
                    requestedRooms.getRoomId(), room.getRoomType(), requestedRooms.getNoOfRooms(),
                    room.getPricePerNight(), totalNights);
            totalAccommodationCost = totalAccommodationCost.add(BigDecimal.valueOf(priceBreakdown.getAccommodationCost()));
            totalGstAmount = totalGstAmount.add(BigDecimal.valueOf(priceBreakdown.getGstAmount()));
            priceDetails.add(priceBreakdown);
        }
        double accRounded = totalAccommodationCost.setScale(2, RoundingMode.HALF_UP).doubleValue();
        double gstRounded = totalGstAmount.setScale(2, RoundingMode.HALF_UP).doubleValue();
        double convenienceFee = priceUtil.getConvenienceFee();
        double totalPayableAmount = priceUtil.calculateTotalPayableAmount(accRounded, gstRounded);
        return PriceCalculationResDTO.builder()
                .priceDetails(priceDetails)
                .totalAccommodationCost(accRounded)
                .convenienceFee(convenienceFee)
                .totalGstAmount(gstRounded)
                .totalPayableAmount(totalPayableAmount)
                .build();
    }

    @Override
    public PriceDTO makePriceDTO(UUID roomId,
                                 RoomTypeEnums roomType,
                                 int noOfRooms,
                                 double pricePerNight,
                                 long totalNights) {
        double accommodationCost = priceUtil.calculateAccommodationCost(noOfRooms, pricePerNight, totalNights);
        double gstPercentage = priceUtil.getGstPercentage(pricePerNight);
        double gstAmount = priceUtil.calculateGstAmount(accommodationCost, pricePerNight);
        double roomTotalAmount = BigDecimal.valueOf(accommodationCost).add(BigDecimal.valueOf(gstAmount))
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
        return PriceDTO.builder()
                .roomId(roomId)
                .roomType(roomType)
                .noOfRooms(noOfRooms)
                .totalNights(totalNights)
                .pricePerNight(pricePerNight)
                .accommodationCost(accommodationCost)
                .gstPercentage(gstPercentage)
                .gstAmount(gstAmount)
                .roomTotalAmount(roomTotalAmount)
                .build();
    }

    @Override
    public double calculateRefundAmount(int noOfRooms,
                                        double pricePerNight,
                                        long totalNights,
                                        double gstPercentage) {
        double accommodationAmount = priceUtil.calculateAccommodationCost(noOfRooms, pricePerNight, totalNights);
        double gstAmount = priceUtil.calculateGstAmountUsingCustomGst(accommodationAmount, gstPercentage);
        return BigDecimal.valueOf(accommodationAmount).add(BigDecimal.valueOf(gstAmount))
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
