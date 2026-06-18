package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;

import java.util.List;
import java.util.UUID;

public interface IRedisReadRepository {

    public RedisPropertyDetailedDTO findPropertyById(UUID propertyId);

    public List<RedisFeedDTO> getFeed();
}
