package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisReadRepository implements IRedisReadRepository {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public RedisPropertyDetailedDTO findPropertyById(UUID propertyId) {
        String key = RedisWriteRepository.redisPropertyKey + propertyId;
        String res;
        try {
            res = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("Redis read failed for key {}: {}", key, e.getMessage());
            return null;
        }
        if (res == null || res.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(res, RedisPropertyDetailedDTO.class);
        } catch (Exception e) {
            log.warn("Corrupt Redis payload for key {}; evicting entry: {}", key, e.getMessage());
            try {
                redisTemplate.delete(key);
            } catch (Exception deleteEx) {
                log.warn("Failed to evict corrupt Redis key {}: {}", key, deleteEx.getMessage());
            }
            return null;
        }
    }

    @Override
    public List<RedisFeedDTO> getFeed() {
        String res;
        try {
            res = redisTemplate.opsForValue().get(RedisWriteRepository.redisFeedKey);
        } catch (Exception e) {
            log.warn("Redis read failed for feed key: {}", e.getMessage());
            return null;
        }
        if (res == null || res.isBlank()) {
            return null;
        }
        try {
            JavaType type = objectMapper.getTypeFactory()
                    .constructCollectionType(List.class, RedisFeedDTO.class);
            return objectMapper.readValue(res, type);
        } catch (Exception e) {
            log.warn("Corrupt Redis feed payload; evicting feed key: {}", e.getMessage());
            try {
                redisTemplate.delete(RedisWriteRepository.redisFeedKey);
            } catch (Exception deleteEx) {
                log.warn("Failed to evict corrupt Redis feed key: {}", deleteEx.getMessage());
            }
            return null;
        }
    }
}
