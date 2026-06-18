package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.ReadDTO.BookingReadDTO;
import com.booking.booking.Entities.BookingViewEntity;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Mapper.BookingReadMapper;
import com.booking.booking.Repositories.BookingViewRepo;
import com.booking.booking.Util.IPriceUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingReadService implements IBookingReadService{

    private final BookingViewRepo bookingViewRepo;
    private final BookingReadMapper bookingReadMapper;
    private final IPriceUtil priceUtil;

    @Override
    public List<BookingReadDTO> getMyBooking(UUID userId, StayStatusEnums stayStatus, int pageSize, int pageNum) {
        Pageable page= PageRequest.of(pageNum,pageSize);
        List<BookingViewEntity> bookings=bookingViewRepo.findByUserIdAndStayStatus(userId,stayStatus,page);
        return getBookings(bookings);
    }

    @Override
    public List<BookingReadDTO> getBookingByPropertyId(UUID hostId,UUID propertyId, StayStatusEnums stayStatus, int pageSize, int pageNum) {
        Pageable page= PageRequest.of(pageNum,pageSize);
        List<BookingViewEntity> bookings=bookingViewRepo.findByPropertyIdAndStayStatus(propertyId,stayStatus,page);
        return getBookings(bookings);
    }

    private List<BookingReadDTO> getBookings(List<BookingViewEntity> bookings){
        List<BookingReadDTO> bookingReadDTOS=new ArrayList<>();
        for(BookingViewEntity booking:bookings){
            long totalNights= ChronoUnit.DAYS.between(booking.getCheckInDate(),booking.getCheckOutDate());
            double accommodationAmount=priceUtil.calculateAccommodationCost(booking.getNoOfRooms(),booking.getPricePerNight(),totalNights);
            double gstAmount=priceUtil.calculateGstAmountUsingCustomGst(accommodationAmount,booking.getGstPercentage());
            // excluding convenience fee
            double totalPrice=accommodationAmount + gstAmount;
            BookingReadDTO dto=bookingReadMapper.toBookingReadDTO(booking,totalPrice,accommodationAmount,gstAmount,totalNights);
            bookingReadDTOS.add(dto);
        }
        return bookingReadDTOS;
    }
}
