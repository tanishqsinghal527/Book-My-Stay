package com.booking.booking.Services.Consumer;

import com.booking.booking.DTO.RedisDTO;
import com.booking.booking.Services.BookingService.IBookingService;
import com.booking.booking.Services.Publisher.PublishToRedis;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConsumeFromRedis {

    private final RedisTemplate<String, String> redisTemplate;
    private final IBookingService bookingService;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 5000)
    public void consume() {
        long now = System.currentTimeMillis();
        Set<String> entries;
        try {
            entries = redisTemplate.opsForZSet().rangeByScore(PublishToRedis.redisKey, 0, now);
        } catch (Exception e) {
            log.warn("Failed to poll Redis delayed cancellation queue: {}", e.getMessage());
            return;
        }
        if (entries == null || entries.isEmpty()) {
            return;
        }
        for (String payload : entries) {
            RedisDTO dto;
            try {
                dto = objectMapper.readValue(payload, RedisDTO.class);
                if (dto == null || dto.getBookingId() == null) {
                    log.warn("Removing malformed cancellation entry from Redis: {}", payload);
                    redisTemplate.opsForZSet().remove(PublishToRedis.redisKey, payload);
                    continue;
                }
            } catch (Exception parseEx) {
                log.error("Unparseable Redis cancellation entry; removing: {}", payload, parseEx);
                redisTemplate.opsForZSet().remove(PublishToRedis.redisKey, payload);
                continue;
            }
            try {
                String res = bookingService.cancelBookingReservation(dto.getBookingId());
                log.info("Processed delayed cancellation for booking {}: {}", dto.getBookingId(), res);
                redisTemplate.opsForZSet().remove(PublishToRedis.redisKey, payload);
            } catch (Exception e) {
                log.error("Transient failure cancelling booking {}; keeping entry for retry", dto.getBookingId(), e);
            }
        }
    }
}
