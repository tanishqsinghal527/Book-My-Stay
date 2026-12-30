package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;

import java.util.List;
import java.util.UUID;

public interface IRedisReadRepository {

    public RedisPropertyDetailedDTO findPropertyById(UUID propertyId);

    default java.util.Map<UUID, RedisPropertyDetailedDTO> findPropertiesByIds(List<UUID> propertyIds) {
        java.util.Map<UUID, RedisPropertyDetailedDTO> map = new java.util.HashMap<>();
        if (propertyIds == null) {
            return map;
        }
        for (UUID id : propertyIds) {
            RedisPropertyDetailedDTO dto = findPropertyById(id);
            if (dto != null) {
                map.put(id, dto);
            }
        }
        return map;
    }

    public List<RedisFeedDTO> getFeed();
}
