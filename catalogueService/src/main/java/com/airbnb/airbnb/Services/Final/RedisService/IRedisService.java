package com.airbnb.airbnb.Services.Final.RedisService;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;

import java.util.List;
import java.util.UUID;

public interface IRedisService {

    public RedisPropertyDetailedDTO getPropertyById(UUID propertyId);

    public void writeByPropertyId(UUID propertyId);

    public void deletePropertyById(UUID propertyId);

    public List<RedisFeedDTO> getFeed();

    public void invalidateFeed();

    public void generateFeed();
}
