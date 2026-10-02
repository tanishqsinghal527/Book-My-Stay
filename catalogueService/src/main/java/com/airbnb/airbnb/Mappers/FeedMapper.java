package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FeedMapper implements IFeedMapper{

    @Override
    public RedisFeedDTO toRedisFeedDTO(PropertyEntity property){
        double pricePerNight=getPricePerNight(property.getRooms());
        return RedisFeedDTO.builder()
                .propertyId(property.getId())
                .propertyType(property.getPropertyType())
                .propertyVerificationStatus(property.getPropertyVerificationStatus())
                .thumbnailImageURL(property.getThumbnailImageURL())
                .avgRating(property.getAvgRating())
                .state(property.getAddress().getState())
                .city(property.getAddress().getCity())
                .pricePerNight(pricePerNight)
                .propertyStatus(property.getPropertyStatus())
                .build();
    }
    public double getPricePerNight(List<RoomEntity> rooms){
        double pricePerNight=Double.MAX_VALUE;
        for(RoomEntity room : rooms){
            pricePerNight=Math.min(pricePerNight,room.getPricePerNight());
        }
        return pricePerNight;
    }
}
