package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;

import java.util.List;
import java.util.UUID;

public interface IRedisWriteRepository {

    public void writePropertyDetailedDTO(RedisPropertyDetailedDTO dto);

    public boolean deletePropertyById(UUID propertyId);

    default boolean deletePropertyById(UUID propertyId, Long aggregateVersion) {
        return deletePropertyById(propertyId);
    }

    public void saveFeed(List<RedisFeedDTO> feed);

    public void invalidateFeed();

    default long currentFeedGeneration() {
        return 0L;
    }

    default boolean saveFeedIfGenerationMatches(List<RedisFeedDTO> feed, long expectedGeneration) {
        saveFeed(feed);
        return true;
    }
}
