package com.booking.booking.Controllers;


import com.booking.booking.DTO.PaymentDTO.ConfirmPaymentReqDTO;
import com.booking.booking.DTO.PaymentDTO.CreatePaymentOrderResDTO;
import com.booking.booking.Services.BookingService.IPaymentService;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class PaymentController {

    private final IPaymentService paymentService;

    @PostMapping("{bookingId}/payments/initiate")
    public CreatePaymentOrderResDTO proceedToPay(@RequestHeader("x-user-id") UUID guestId, @PathVariable UUID bookingId) throws RazorpayException{
        return paymentService.proceedToPay(guestId,bookingId);
    }

    @PatchMapping("/{bookingId}/payments/confirm")
    public String confirmPayment(@RequestHeader("x-user-id") UUID guestId, @PathVariable UUID bookingId,
                                 @RequestBody ConfirmPaymentReqDTO dto) throws Exception{
       return paymentService.confirmPayment(guestId,bookingId,dto);
    }
}
