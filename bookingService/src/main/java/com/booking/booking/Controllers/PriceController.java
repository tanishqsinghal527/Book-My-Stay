package com.booking.booking.Controllers;

import com.booking.booking.DTO.PriceCalculationReqDTO;
import com.booking.booking.DTO.PriceCalculationResDTO;
import com.booking.booking.Services.IPriceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class PriceController {

    private final IPriceService priceService;

    @PostMapping("/calculate")
    public ResponseEntity<PriceCalculationResDTO> calculateBookingPrice(@RequestBody PriceCalculationReqDTO dto){
        PriceCalculationResDTO res=priceService.calculateBookingPrice(dto);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }
}
