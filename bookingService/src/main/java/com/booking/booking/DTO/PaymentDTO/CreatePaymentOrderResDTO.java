package com.booking.booking.DTO.PaymentDTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreatePaymentOrderResDTO {

    private UUID bookingId;

    private String razorPayOrderId;

    private double totalPayableAmount;

    private String currency;
}
