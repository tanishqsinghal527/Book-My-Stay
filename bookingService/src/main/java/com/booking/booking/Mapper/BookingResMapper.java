package com.booking.booking.Mapper;

import com.booking.booking.DTO.*;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.ReserveResDTO.PriceDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveResDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveRoomResDTO;
import com.booking.booking.Enums.RoomTypeEnums;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
public class BookingResMapper {

    public ReserveResDTO reserveResDTO(ReserveReqDTO dto, HashMap<UUID, PriceDTO> priceMap, double totalPayableAmount, UUID bookingId,
                                        HashMap<UUID,RoomResDTO> roomMap, List<ReserveRoomReqDTO> rooms,
                                       double convenienceFee){
        List<PriceDTO> priceDTOS = new ArrayList<>();
        double totalAccommodationCost = 0.0;
        double totalGstAmount = 0.0;
        for (UUID roomId : priceMap.keySet()) {
            PriceDTO p = priceMap.get(roomId);
            priceDTOS.add(p);
            totalAccommodationCost += p.getAccommodationCost();
            totalGstAmount += p.getGstAmount();
        }
        List<ReserveRoomResDTO> reserveRoomResDTOS = new ArrayList<>();
        for (ReserveRoomReqDTO room : rooms) {
            RoomResDTO roomResDTO = roomMap.get(room.getRoomId());
            ReserveRoomResDTO reserveRoomResDTO = toReserveRoomResDTO(room, roomResDTO.getRoomType());
            reserveRoomResDTOS.add(reserveRoomResDTO);
        }
        return ReserveResDTO.builder()
                .bookingId(bookingId)
                .propertyId(dto.getPropertyId())
                .totalAccommodationCost(totalAccommodationCost)
                .totalGstAmount(totalGstAmount)
                .totalPayableAmount(totalPayableAmount)
                .rooms(reserveRoomResDTOS)
                .price(priceDTOS)
                .convenienceFee(convenienceFee)
                .build();
    }

    private ReserveRoomResDTO toReserveRoomResDTO(ReserveRoomReqDTO dto, RoomTypeEnums roomType){
        return ReserveRoomResDTO.builder()
                .roomId(dto.getRoomId())
                .roomType(roomType)
                .checkInDate(dto.getCheckInDate())
                .checkOutDate(dto.getCheckOutDate())
                .noOfRooms(dto.getNoOfRooms())
                .noOfInfants(dto.getNoOfInfants())
                .noOfAdults(dto.getNoOfAdults())
                .noOfChildren(dto.getNoOfChildren())
                .guestName(dto.getGuestName())
                .guestContactNumber(dto.getGuestContactNumber())
                .guestEmail(dto.getGuestEmail())
                .build();
    }

}
