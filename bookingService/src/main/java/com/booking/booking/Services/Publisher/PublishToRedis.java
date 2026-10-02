package com.booking.booking.Services.Publisher;

import com.booking.booking.DTO.RedisDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PublishToRedis {

    // redis opsForZSet is a sorted set that takes (key, member, score), and it is sorted on the basis of score

    private final RedisTemplate<String,String> redisTemplate;
    public static final String redisKey="CANCEL:REGISTRATION:DELAY";
    private final ObjectMapper objectMapper;

    public void publishToRedis(UUID bookingId,UUID guestId){
        RedisDTO dto=RedisDTO.builder()
                .bookingId(bookingId)
                .guestId(guestId)
                .build();
        String payload=objectMapper.writeValueAsString(dto);
        log.info("Publishing to redis for bookingId: {}",payload);
        long executeAt = Instant.now().plus(Duration.ofMinutes(10)).toEpochMilli();
        redisTemplate.opsForZSet().add(redisKey,payload,executeAt);
    }
}
