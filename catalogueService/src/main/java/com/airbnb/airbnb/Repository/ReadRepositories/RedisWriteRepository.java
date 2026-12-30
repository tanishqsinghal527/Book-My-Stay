package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RedisWriteRepository implements IRedisWriteRepository {

    private final RedisTemplate<String, String> redisTemplate;
    public static final String redisPropertyKey="REDIS:PROPERTY:ID:";
    private final ObjectMapper objectMapper;
    public static final String  redisFeedKey="REDIS:FEED";
    private static final String redisFeedDateKey="REDIS:FEED:GENERATION:DATE";

    // if key-exist than it will overwrite the feed else save the new feed
    @Override
    public void saveFeed(List<RedisFeedDTO> feed){
        String obj=objectMapper.writeValueAsString(feed);
        redisTemplate.opsForValue().set(redisFeedKey,obj);
    }

    @Override
    public void writePropertyDetailedDTO(RedisPropertyDetailedDTO dto){
        String obj=objectMapper.writeValueAsString(dto);
        redisTemplate.opsForValue().set(redisPropertyKey+dto.getPropertyId(),obj);
    }

    @Override
    public boolean deletePropertyById(UUID propertyId){

        return Boolean.TRUE.equals(redisTemplate.delete(redisPropertyKey+propertyId));
    }


}
