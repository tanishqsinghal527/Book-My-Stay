package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FeedMapper implements IFeedMapper{

    @Override
    public RedisFeedDTO toRedisFeedDTO(PropertyEntity property){
        double pricePerNight=getPricePerNight(property.getRooms());
        String state=null;
        String city=null;
        if(property.getAddress()!=null){
            state=property.getAddress().getState();
            city=property.getAddress().getCity();
        }
        return RedisFeedDTO.builder()
                .propertyId(property.getId())
                .propertyName(property.getPropertyName())
                .propertyType(property.getPropertyType())
                .propertyVerificationStatus(property.getPropertyVerificationStatus())
                .thumbnailImageURL(property.getThumbnailImageURL())
                .avgRating(property.getAvgRating())
                .state(state)
                .city(city)
                .pricePerNight(pricePerNight)
                .propertyStatus(property.getPropertyStatus())
                .build();
    }
    public double getPricePerNight(List<RoomEntity> rooms){
        if(rooms==null || rooms.isEmpty()){
            return 0.0;
        }
        double pricePerNight=Double.MAX_VALUE;
        for(RoomEntity room : rooms){
            if(room.getRoomVerificationStatus()== VerificationStatusEnums.VERIFIED && room.getActiveStatusEnums()== ActiveStatusEnums.ACTIVE){
                pricePerNight=Math.min(pricePerNight,room.getPricePerNight());
            }
        }
        return pricePerNight==Double.MAX_VALUE ? 0.0 : pricePerNight;
    }
}
