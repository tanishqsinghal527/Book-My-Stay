package com.booking.booking.Mapper;

import com.booking.booking.DTO.ContextDTO.CreateBookingContextDTO;
import com.booking.booking.DTO.ContextDTO.CreateBookingRoomContextDTO;
import com.booking.booking.DTO.PropertyResDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveRoomReqDTO;
import com.booking.booking.DTO.RoomResDTO;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ContextMapper {

    public CreateBookingContextDTO toCreateBookingContextDTO(ReserveReqDTO dto,int totalNoOfRooms,double totalPrice,double convenienceFee,
                                                             UUID guestId){
        return CreateBookingContextDTO.builder()
                .userId(guestId)
                .hostId(dto.getHostId())
                .propertyId(dto.getPropertyId())
                .totalNoOfRooms(totalNoOfRooms)
                .totalPrice(totalPrice)
                .convenienceFee(convenienceFee)
                .build();

    }

    public CreateBookingRoomContextDTO toCreateBookingRoomContextDTO(ReserveRoomReqDTO dto, UUID bookingId, RoomResDTO room,
                                                                     PropertyResDTO property, double gst){
        return CreateBookingRoomContextDTO.builder()
                .bookingId(bookingId)
                .propertyName(property.getPropertyName())
                .propertyThumbnailImage(property.getThumbnailImageURL())
                .state(property.getAddress().getState())
                .city(property.getAddress().getCity())
                .roomId(dto.getRoomId())
                .roomType(room.getRoomType())
                .roomThumbnailImage(room.getRoomThumbnailImageURL())
                .checkInDate(dto.getCheckInDate())
                .checkOutDate(dto.getCheckOutDate())
                .checkInTime(property.getCheckInTime())
                .checkOutTime(property.getCheckOutTime())
                .guestName(dto.getGuestName())
                .guestContactNumber(dto.getGuestContactNumber())
                .guestEmailId(dto.getGuestEmail())
                .noOfRooms(dto.getNoOfRooms())
                .noOfInfants(dto.getNoOfInfants())
                .noOfAdults(dto.getNoOfAdults())
                .noOfChildren(dto.getNoOfChildren())
                .pricePerNight(room.getPricePerNight())
                .gst(gst)
                .build();
    }
}
