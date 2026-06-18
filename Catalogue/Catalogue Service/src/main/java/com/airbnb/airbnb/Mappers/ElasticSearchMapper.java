package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ElasticSearchMapper implements IElasticSearchMapper{

    @Override
    public ElasticSearchDocument toElasticSearchDocument(PropertyEntity property){
        List<String> propertyAmenities=new ArrayList<>();
        List<String> roomAmenities=new ArrayList<>();
        double startingPricePerNight=0.0;
        List<String> roomDescriptions=new ArrayList<>();
        for(PropertyAmenitiesEntity amenities:property.getPropertyAmenities()){
            propertyAmenities.add(amenities.getAmenity().getAmenityName());
        }
        for(RoomEntity room:property.getRooms()){
            if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE) {
                if (startingPricePerNight == 0.0 || startingPricePerNight > room.getPricePerNight()) {
                    startingPricePerNight = room.getPricePerNight();
                }
                roomDescriptions.add(room.getRoomDescription());
                for (RoomAmenitiesEntity amenities : room.getRoomAmenities()) {
                    roomAmenities.add(amenities.getAmenity().getAmenityName());
                }
            }
        }
        return ElasticSearchDocument.builder()
                .propertyId(property.getId())
                .propertyType(property.getPropertyType())
                .propertyName(property.getPropertyName())
                .state(property.getAddress().getState())
                .city(property.getAddress().getCity())
                .propertyDescription(property.getPropertyDescription())
                .startingPricePerNight(startingPricePerNight)
                .roomDescriptions(roomDescriptions)
                .propertyAmenities(propertyAmenities)
                .roomAmenities(roomAmenities)
                .build();
    }
}
