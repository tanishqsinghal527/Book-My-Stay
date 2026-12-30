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
        if(property.getPropertyAmenities()!=null){
            for(PropertyAmenitiesEntity amenities:property.getPropertyAmenities()){
                if(amenities.getAmenity()!=null){
                    propertyAmenities.add(amenities.getAmenity().getAmenityName());
                }
            }
        }
        if(property.getRooms()!=null){
            for(RoomEntity room:property.getRooms()){
                if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE) {
                    if (startingPricePerNight == 0.0 || startingPricePerNight > room.getPricePerNight()) {
                        startingPricePerNight = room.getPricePerNight();
                    }
                    roomDescriptions.add(room.getRoomDescription());
                    if(room.getRoomAmenities()!=null){
                        for (RoomAmenitiesEntity amenities : room.getRoomAmenities()) {
                            if(amenities.getAmenity()!=null){
                                roomAmenities.add(amenities.getAmenity().getAmenityName());
                            }
                        }
                    }
                }
            }
        }
        String state=property.getAddress()!=null ? property.getAddress().getState() : null;
        String city=property.getAddress()!=null ? property.getAddress().getCity() : null;
        return ElasticSearchDocument.builder()
                .propertyId(property.getId())
                .propertyType(property.getPropertyType())
                .propertyName(property.getPropertyName())
                .state(state)
                .city(city)
                .propertyDescription(property.getPropertyDescription())
                .startingPricePerNight(startingPricePerNight)
                .roomDescriptions(roomDescriptions)
                .propertyAmenities(propertyAmenities)
                .roomAmenities(roomAmenities)
                .build();
    }
}
