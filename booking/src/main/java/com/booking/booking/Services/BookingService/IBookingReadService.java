package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.ReadDTO.BookingReadDTO;
import com.booking.booking.Enums.StayStatusEnums;

import java.util.List;
import java.util.UUID;

public interface IBookingReadService {

    public List<BookingReadDTO> getMyBooking(UUID userId, StayStatusEnums stayStatus, int pageSize, int pageNum);

    public List<BookingReadDTO> getBookingByPropertyId(UUID hostId,UUID propertyId,StayStatusEnums stayStatus,int pageSize,int pageNum);

}
