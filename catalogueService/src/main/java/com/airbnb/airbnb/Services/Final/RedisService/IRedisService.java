package com.airbnb.airbnb.Services.Final.RedisService;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;

import java.util.List;
import java.util.UUID;

public interface IRedisService {

    public RedisPropertyDetailedDTO getPropertyById(UUID propertyId);

    default java.util.Map<UUID, RedisPropertyDetailedDTO> getPropertiesByIds(List<UUID> propertyIds) {
        java.util.Map<UUID, RedisPropertyDetailedDTO> result = new java.util.HashMap<>();
        if (propertyIds == null) {
            return result;
        }
        for (UUID id : propertyIds) {
            RedisPropertyDetailedDTO dto = getPropertyById(id);
            if (dto != null) {
                result.put(id, dto);
            }
        }
        return result;
    }

    public void writeByPropertyId(UUID propertyId);

    public void deletePropertyById(UUID propertyId);

    default void deletePropertyById(UUID propertyId, Long aggregateVersion) {
        deletePropertyById(propertyId);
    }

    public List<RedisFeedDTO> getFeed();

    public void invalidateFeed();

    public void generateFeed();
}
