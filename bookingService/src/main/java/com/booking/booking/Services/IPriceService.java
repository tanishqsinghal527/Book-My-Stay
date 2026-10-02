package com.booking.booking.Services;

import com.booking.booking.DTO.PriceCalculationReqDTO;
import com.booking.booking.DTO.PriceCalculationResDTO;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.Enums.RoomTypeEnums;

import java.util.UUID;

public interface IPriceService {

    // controller bss iska bnega
    public PriceCalculationResDTO calculateBookingPrice(PriceCalculationReqDTO dto);

    public PriceDTO makePriceDTO(UUID roomId,
                                 RoomTypeEnums roomType,
                                 int noOfRooms,
                                 double pricePerNight,
                                 long totalNights);

    public double calculateRefundAmount(int noOfRooms,
                                        double pricePerNight,
                                        long totalNights,
                                        double gstPercentage);
}
