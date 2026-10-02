package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.fasterxml.jackson.core.type.TypeReference;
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
public class RedisReadRepository implements IRedisReadRepository{

    private final RedisTemplate<String,String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public RedisPropertyDetailedDTO findPropertyById(UUID propertyId){
        String res=redisTemplate.opsForValue().get(RedisWriteRepository.redisPropertyKey+propertyId);
        log.info(res);
        if(res==null){
            return null;
        }
        return objectMapper.readValue(res,RedisPropertyDetailedDTO.class);
    }

    @Override
    public List<RedisFeedDTO> getFeed(){
        String res=redisTemplate.opsForValue().get(RedisWriteRepository.redisFeedKey);
        if(res==null || res.isBlank()){
            return List.of();
        }
        JavaType type = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, RedisFeedDTO.class);
        return  objectMapper.readValue(res, type);
    }

}
