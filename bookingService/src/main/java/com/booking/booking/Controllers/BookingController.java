package com.booking.booking.Controllers;


import com.booking.booking.DTO.ReadDTO.BookingReadDTO;
import com.booking.booking.DTO.ReserveReqDTO.ReserveReqDTO;
import com.booking.booking.DTO.ReserveResDTO.ReserveResDTO;
import com.booking.booking.Enums.StayStatusEnums;
import com.booking.booking.Services.BookingService.IBookingModifyService;
import com.booking.booking.Services.BookingService.IBookingReadService;
import com.booking.booking.Services.BookingService.IBookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/bookings")
@Slf4j
public class BookingController {

    private final IBookingService bookingService;
    private final IBookingReadService bookingReadService;
    private final IBookingModifyService bookingModifyService;

    // user creates a booking
    @PostMapping
    public ReserveResDTO createBooking(@RequestHeader("x-user-id") UUID guestId,
                                       @RequestHeader(value = "x-idempotency-key", required = false) String idempotencyKey,
                                       @RequestBody ReserveReqDTO dto){

        return bookingService.createBooking(guestId, dto, idempotencyKey);
    }


    // as it can be the guestId or the hostId that's why i had used userId
     @GetMapping("/my")
    public List<BookingReadDTO> getMyBooking(@RequestHeader("x-user-id") UUID userId,
                                             @RequestParam("stayStatus") StayStatusEnums stayStatus,
                                             @RequestParam("pageSize") int pageSize,
                                             @RequestParam("pageNum") int pageNum){
        log.info("req received {}",userId);
        return bookingReadService.getMyBooking(userId,stayStatus,pageSize,pageNum);
    }

    @GetMapping("/properties/{propertyId}")
    public List<BookingReadDTO> getBookingByPropertyId(@RequestHeader("x-user-id") UUID hostId,
                                                        @PathVariable UUID propertyId,
                                                        @RequestParam("stayStatus") StayStatusEnums stayStatus,
                                                        @RequestParam("pageSize") int pageSize,
                                                        @RequestParam("pageNum") int pageNum){
        return bookingReadService.getBookingByPropertyId(hostId,propertyId,stayStatus,pageSize,pageNum);
    }

    @PatchMapping("/{bookingId}/rooms/{roomId}/cancel")
    public String cancelRoomByGuest(@RequestHeader("x-user-id") UUID guestId,
                             @PathVariable UUID bookingId,
                             @PathVariable UUID roomId){
        return  bookingModifyService.cancelRoomByGuest(guestId,bookingId,roomId);
    }

    @PatchMapping("/{bookingId}/rooms/{roomId}/cancel/host")
    public String cancelRoomByHost(@RequestHeader("x-user-id") UUID hostId,
                                    @PathVariable UUID bookingId,
                                    @PathVariable UUID roomId){
        return  bookingModifyService.cancelRoomByHost(hostId,bookingId,roomId);
    }

    // here guest is host so will just check weather the booking is of that guest or not
    @PatchMapping("/{bookingId}/rooms/{roomId}/check-in")
    public String checkIn(@RequestHeader("x-user-id") UUID hostId,
                          @PathVariable UUID bookingId,
                          @PathVariable UUID roomId){
        return bookingModifyService.checkIn(hostId,bookingId,roomId);
    }

    @PatchMapping("/{bookingId}/rooms/{roomId}/check-out")
    public String checkOut(@RequestHeader("x-user-id") UUID hostId,
                           @PathVariable UUID bookingId,
                           @PathVariable UUID roomId){
        return bookingModifyService.checkOut(hostId,bookingId,roomId);
    }


}
