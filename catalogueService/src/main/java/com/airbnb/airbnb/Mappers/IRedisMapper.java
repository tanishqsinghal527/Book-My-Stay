package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;

public interface IRedisMapper {

    public RedisPropertyDetailedDTO toRedisPropertyDetailedDTO(PropertyEntity property);
}
