package com.booking.booking.Services.Consumer;

import com.booking.booking.DTO.RedisDTO;
import com.booking.booking.Services.BookingService.IBookingService;
import com.booking.booking.Services.Publisher.PublishToRedis;
import com.fasterxml.jackson.core.JsonProcessingException;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsumeFromRedis {

    private final RedisTemplate<String,String> redisTemplate;
    private final IBookingService bookingService;
    private final ObjectMapper objectMapper;

    // runs 5 seconds after the previous execution finishes.
    @Scheduled(fixedDelay = 5000)
    public void consume() throws JsonProcessingException {
        long now = System.currentTimeMillis();
        Set<String> entries = redisTemplate.opsForZSet().rangeByScore(PublishToRedis.redisKey, 0, now);
        log.info("trying to consume");
        if (entries == null || entries.isEmpty()) {
            return;
        }
        log.info("consuming from redis, count: {}", entries.size());
        for (String payload : entries) {
            try {
                RedisDTO dto = objectMapper.readValue(payload, RedisDTO.class);
                String res=bookingService.cancelBookingReservation(dto.getBookingId());
                log.info("res of cancel Booking reservation {}",res);
            } catch (Exception e) {
                log.error("failed to process redis entry: {}", payload, e);
            } finally {
                long removedCount = redisTemplate.opsForZSet().remove(PublishToRedis.redisKey, payload);
                log.info("{} entry removed", removedCount);
            }
        }
    }

}
