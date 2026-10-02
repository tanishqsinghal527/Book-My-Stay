package com.booking.booking.Mapper;

import com.booking.booking.DTO.ReadDTO.BookingReadDTO;
import com.booking.booking.Entities.BookingViewEntity;
import org.springframework.stereotype.Service;

@Service
public class BookingReadMapper {

    public BookingReadDTO toBookingReadDTO(BookingViewEntity entity,double totalPrice,double accommodationAmount,double gstAmount,long totalNights){
        return BookingReadDTO.builder()
                .bookingId(entity.getBookingId())
                .roomId(entity.getRoomId())
                .propertyName(entity.getPropertyName())
                .state(entity.getState())
                .city(entity.getCity())
                .roomThumbnailImage(entity.getRoomThumbnailImage())
                .roomType(entity.getRoomType())
                .checkInDate(entity.getCheckInDate())
                .checkOutDate(entity.getCheckOutDate())
                .checkInTime(entity.getCheckInTime())
                .checkOutTime(entity.getCheckOutTime())
                .noOfRooms(entity.getNoOfRooms())
                .noOfInfants(entity.getNoOfInfants())
                .noOfAdults(entity.getNoOfAdults())
                .noOfChildren(entity.getNoOfChildren())
                .stayStatus(entity.getStayStatus())
                .guestName(entity.getGuestName())
                .guestContactNumber(entity.getGuestContactNumber())
                .guestEmailId(entity.getGuestEmailId())
                .totalNights(totalNights)
                .pricePerNight(entity.getPricePerNight())
                .totalAccommodationAmount(accommodationAmount)
                .gstPercentage(entity.getGstPercentage())
                .gstAmount(gstAmount)
                .totalPrice(totalPrice)
                .build();
    }
}
