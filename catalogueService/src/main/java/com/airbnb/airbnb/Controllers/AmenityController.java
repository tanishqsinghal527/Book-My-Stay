package com.airbnb.airbnb.Controllers;

import com.airbnb.airbnb.DTO.AddNewAmenityReqDTO;
import com.airbnb.airbnb.DTO.GetAllAmenitiesResDTO;
import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import com.airbnb.airbnb.Services.Final.AmenityService.IAmenityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalogue")
@RequiredArgsConstructor
public class AmenityController {

    private final IAmenityService amenityService;


    @PostMapping("/amenities")
    public String addAmenity(@RequestBody AddNewAmenityReqDTO dto){
        return amenityService.addAmenity(dto.getAmenityName(),dto.getAmenityType());
    }

    @DeleteMapping("/amenities/{amenityId}")
    public String deleteAmenity(@PathVariable UUID amenityId){
        return amenityService.deleteAmenity(amenityId);
    }

    @GetMapping("/amenities/room")
    public GetAllAmenitiesResDTO getAllRoomAmenities(){
        return amenityService.getAllRoomAmenities();
    }

    @GetMapping("/amenities/property")
    public GetAllAmenitiesResDTO getAllPropertyAmenities(){
        return amenityService.getAllPropertyAmenities();
    }

}
