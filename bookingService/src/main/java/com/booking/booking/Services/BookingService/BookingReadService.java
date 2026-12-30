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

    private List<BookingReadDTO> getBookings(List<BookingViewEntity> bookings) {
        List<BookingReadDTO> bookingReadDTOS = new ArrayList<>();
        for (BookingViewEntity booking : bookings) {
            long totalNights = ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate());
            // Use stored decimal line amounts with BigDecimal fallback for legacy rows (B15)
            java.math.BigDecimal acc = booking.getLineAccommodationAmount() != null
                    ? booking.getLineAccommodationAmount().setScale(2, java.math.RoundingMode.HALF_UP)
                    : java.math.BigDecimal.valueOf(priceUtil.calculateAccommodationCost(
                            booking.getNoOfRooms(), booking.getPricePerNight(), totalNights));
            java.math.BigDecimal gst = booking.getLineGstAmount() != null
                    ? booking.getLineGstAmount().setScale(2, java.math.RoundingMode.HALF_UP)
                    : java.math.BigDecimal.valueOf(priceUtil.calculateGstAmountUsingCustomGst(
                            acc.doubleValue(), booking.getGstPercentage()));
            java.math.BigDecimal total = booking.getLineTotalAmount() != null
                    ? booking.getLineTotalAmount().setScale(2, java.math.RoundingMode.HALF_UP)
                    : acc.add(gst).setScale(2, java.math.RoundingMode.HALF_UP);
            BookingReadDTO dto = bookingReadMapper.toBookingReadDTO(
                    booking, total.doubleValue(), acc.doubleValue(), gst.doubleValue(), totalNights);
            bookingReadDTOS.add(dto);
        }
        return bookingReadDTOS;
    }
}
