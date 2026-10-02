package com.booking.booking.Services.BookingService;

import com.booking.booking.DTO.PaymentDTO.ConfirmPaymentReqDTO;
import com.booking.booking.DTO.PaymentDTO.CreatePaymentOrderResDTO;
import com.razorpay.RazorpayException;

import java.util.UUID;

public interface IPaymentService {

    public CreatePaymentOrderResDTO proceedToPay(UUID guestId,UUID bookingId) throws RazorpayException;

    public String confirmPayment(UUID guestId,UUID bookingId,ConfirmPaymentReqDTO dto)throws Exception;
}
