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

    private void validatePagination(int pageSize, int pageNum) {
        if (pageNum < 0) {
            throw new com.booking.booking.Exceptions.InvalidBookingException("pageNum must be >= 0");
        }
        if (pageSize <= 0 || pageSize > 100) {
            throw new com.booking.booking.Exceptions.InvalidBookingException("pageSize must be between 1 and 100");
        }
    }

    @Override
    public List<BookingReadDTO> getMyBooking(UUID userId, StayStatusEnums stayStatus, int pageSize, int pageNum) {
        validatePagination(pageSize, pageNum);
        Pageable page = PageRequest.of(pageNum, pageSize,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Order.desc("checkInDate"),
                        org.springframework.data.domain.Sort.Order.asc("bookingRoomId")));
        List<BookingViewEntity> bookings = bookingViewRepo.findByUserIdAndStayStatus(userId, stayStatus, page);
        return getBookings(bookings);
    }

    @Override
    public List<BookingReadDTO> getBookingByPropertyId(UUID hostId, UUID propertyId, StayStatusEnums stayStatus, int pageSize, int pageNum) {
        validatePagination(pageSize, pageNum);
        Pageable page = PageRequest.of(pageNum, pageSize,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Order.desc("checkInDate"),
                        org.springframework.data.domain.Sort.Order.asc("bookingRoomId")));
        List<BookingViewEntity> bookings = bookingViewRepo.findByPropertyIdAndHostIdAndStayStatus(propertyId, hostId, stayStatus, page);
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
