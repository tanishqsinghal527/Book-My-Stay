package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisWriteRepository implements IRedisWriteRepository {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public static final String redisPropertyKey = "REDIS:PROPERTY:ID:";
    public static final String redisFeedKey = "REDIS:FEED";

    @Value("${redis.property.ttl.seconds:3600}")
    private long propertyTtlSeconds;

    @Value("${redis.feed.ttl.seconds:86400}")
    private long feedTtlSeconds;

    @Override
    public void saveFeed(List<RedisFeedDTO> feed) {
        try {
            String obj = objectMapper.writeValueAsString(feed);
            redisTemplate.opsForValue().set(redisFeedKey, obj, Duration.ofSeconds(feedTtlSeconds));
        } catch (Exception e) {
            log.warn("Failed to write Redis feed: {}", e.getMessage());
        }
    }

    @Override
    public void invalidateFeed() {
        try {
            redisTemplate.delete(redisFeedKey);
        } catch (Exception e) {
            log.warn("Failed to invalidate Redis feed: {}", e.getMessage());
        }
    }

    @Override
    public void writePropertyDetailedDTO(RedisPropertyDetailedDTO dto) {
        try {
            String obj = objectMapper.writeValueAsString(dto);
            redisTemplate.opsForValue().set(redisPropertyKey + dto.getPropertyId(), obj, Duration.ofSeconds(propertyTtlSeconds));
        } catch (Exception e) {
            log.warn("Failed to write property {} to Redis: {}", dto.getPropertyId(), e.getMessage());
        }
    }

    @Override
    public boolean deletePropertyById(UUID propertyId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.delete(redisPropertyKey + propertyId));
        } catch (Exception e) {
            log.warn("Failed to delete property {} from Redis: {}", propertyId, e.getMessage());
            return false;
        }
    }
}
