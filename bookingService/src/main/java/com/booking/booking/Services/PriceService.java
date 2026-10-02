package com.booking.booking.Services;

import com.booking.booking.DTO.*;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.Enums.RoomTypeEnums;
import com.booking.booking.Gateway.IGateway;
import com.booking.booking.Util.IPriceUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PriceService implements IPriceService {

    private final IPriceUtil priceUtil;
    private final IPropertyService propertyService;

    @Override
    public PriceCalculationResDTO calculateBookingPrice(PriceCalculationReqDTO dto){
        HashSet<UUID> requestedRoomsMap=new HashSet<>();
        for(RoomPriceCalculationReqDTO room : dto.getRooms()){
            requestedRoomsMap.add(room.getRoomId());
        }
        PropertyResDTO property=propertyService.findPropertyById(dto.getPropertyId());
        HashMap<UUID, RoomResDTO> validatedRoomsMap=propertyService.validateAndGetRequestedRooms(requestedRoomsMap,property.getRooms());
        List<PriceDTO> priceDetails=new ArrayList<>();
        double totalAccommodationCost=0.0;
        double totalGstAmount=0.0;
        for(RoomPriceCalculationReqDTO requestedRooms : dto.getRooms()){
            RoomResDTO room=validatedRoomsMap.get(requestedRooms.getRoomId());
            LocalDate checkInDate=requestedRooms.getCheckInDate();
            LocalDate checkOutDate=requestedRooms.getCheckOutDate();
            long totalNights= ChronoUnit.DAYS.between(checkInDate,checkOutDate);
            PriceDTO priceBreakdown=makePriceDTO(requestedRooms.getRoomId(),room.getRoomType(),requestedRooms.getNoOfRooms(),room.getPricePerNight(),totalNights);
            totalAccommodationCost+=priceBreakdown.getAccommodationCost();
            totalGstAmount+=priceBreakdown.getGstAmount();
            priceDetails.add(priceBreakdown);
        }
        double convenienceFee=priceUtil.getConvenienceFee();
        double totalPayableAmount=priceUtil.calculateTotalPayableAmount(totalAccommodationCost,totalGstAmount);
        return PriceCalculationResDTO.builder()
                .priceDetails(priceDetails)
                .totalAccommodationCost(totalAccommodationCost)
                .convenienceFee(convenienceFee)
                .totalGstAmount(totalGstAmount)
                .totalPayableAmount(totalPayableAmount)
                .build();
    }

    @Override
    public PriceDTO makePriceDTO(UUID roomId,
                                 RoomTypeEnums roomType,
                                 int noOfRooms,
                                 double pricePerNight,
                                 long totalNights){

        double accommodationCost=priceUtil.calculateAccommodationCost(noOfRooms,pricePerNight,totalNights);
        double gstPercentage=priceUtil.getGstPercentage(pricePerNight);
        double gstAmount= priceUtil.calculateGstAmount(accommodationCost,pricePerNight);
        double roomTotalAmount=priceUtil.calculateRoomTotalAmount(noOfRooms,pricePerNight,totalNights);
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
                                        double gstPercentage){
        double accommodationAmount=priceUtil.calculateAccommodationCost(noOfRooms,pricePerNight,totalNights);
        double gstAmount=priceUtil.calculateGstAmountUsingCustomGst(accommodationAmount,gstPercentage);
        return accommodationAmount+gstAmount;
    }


}
