package com.booking.booking.Controllers.Prac;

import com.booking.booking.DTO.PropertyResDTO;
import com.booking.booking.Gateway.IGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/")
public class GatewayController {

    private final IGateway gateway;

    @GetMapping("{propertyId}")
    public PropertyResDTO getPropertyById(@PathVariable UUID propertyId){
        return gateway.getPropertyById(propertyId);
    }
}
