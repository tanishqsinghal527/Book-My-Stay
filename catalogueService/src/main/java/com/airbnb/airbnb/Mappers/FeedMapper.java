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
        Double pricePerNight = getPricePerNight(property.getRooms());
        if (pricePerNight == null) {
            return null;
        }
        String state = null;
        String city = null;
        if (property.getAddress() != null) {
            state = property.getAddress().getState();
            city = property.getAddress().getCity();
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

    public Double getPricePerNight(List<RoomEntity> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return null;
        }
        Double pricePerNight = null;
        for (RoomEntity room : rooms) {
            if (room.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED
                    && room.getActiveStatusEnums() == ActiveStatusEnums.ACTIVE
                    && room.getPricePerNight() > 0) {
                if (pricePerNight == null || room.getPricePerNight() < pricePerNight) {
                    pricePerNight = room.getPricePerNight();
                }
            }
        }
        return pricePerNight;
    }
}
