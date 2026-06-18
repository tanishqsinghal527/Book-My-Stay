package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;

public interface IFeedMapper {

    public RedisFeedDTO toRedisFeedDTO(PropertyEntity property);
}
