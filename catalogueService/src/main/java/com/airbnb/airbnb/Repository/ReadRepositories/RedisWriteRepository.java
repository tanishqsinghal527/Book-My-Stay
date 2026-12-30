package com.airbnb.airbnb.Repository.ReadRepositories;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.Exceptions.Exception.DownstreamServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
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
    public static final String redisPropertyVersionKey = "REDIS:PROPERTY:VERSION:";
    public static final String redisFeedKey = "REDIS:FEED";
    public static final String redisFeedGenKey = "REDIS:FEED:GEN";

    // Atomic version-guarded property write (C06): only writes if incomingVersion >= high-water mark
    private static final DefaultRedisScript<Long> VERSIONED_PROPERTY_SET_SCRIPT = new DefaultRedisScript<>(
            "local cur = tonumber(redis.call('GET', KEYS[2]) or '-1') " +
            "local inc = tonumber(ARGV[2]) " +
            "if inc < cur then return 0 end " +
            "redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[3]) " +
            "redis.call('SET', KEYS[2], tostring(inc)) " +
            "return 1",
            Long.class);

    // Atomic generation-guarded feed write (C06)
    private static final DefaultRedisScript<Long> VERSIONED_FEED_SET_SCRIPT = new DefaultRedisScript<>(
            "local cur = tonumber(redis.call('GET', KEYS[2]) or '0') " +
            "local expected = tonumber(ARGV[2]) " +
            "if cur ~= expected then return 0 end " +
            "redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[3]) " +
            "return 1",
            Long.class);

    // Atomic delete + high-water mark retention so paused older writers cannot undo invalidation (C06)
    private static final DefaultRedisScript<Long> DELETE_WITH_TOMBSTONE_SCRIPT = new DefaultRedisScript<>(
            "local deleted = redis.call('DEL', KEYS[1]) " +
            "if ARGV[1] ~= '' then " +
            "  local cur = tonumber(redis.call('GET', KEYS[2]) or '-1') " +
            "  local inc = tonumber(ARGV[1]) " +
            "  if inc > cur then redis.call('SET', KEYS[2], tostring(inc)) end " +
            "end " +
            "return deleted",
            Long.class);

    @Value("${redis.property.ttl.seconds:3600}")
    private long propertyTtlSeconds;

    @Value("${redis.feed.ttl.seconds:86400}")
    private long feedTtlSeconds;

    public long currentFeedGeneration() {
        try {
            String val = redisTemplate.opsForValue().get(redisFeedGenKey);
            return val == null || val.isBlank() ? 0L : Long.parseLong(val);
        } catch (Exception e) {
            throw new DownstreamServiceException("Failed to read Redis feed generation", e);
        }
    }

    @Override
    public void saveFeed(List<RedisFeedDTO> feed) {
        saveFeedIfGenerationMatches(feed, currentFeedGeneration());
    }

    public boolean saveFeedIfGenerationMatches(List<RedisFeedDTO> feed, long expectedGeneration) {
        try {
            String obj = objectMapper.writeValueAsString(feed);
            Long res = redisTemplate.execute(
                    VERSIONED_FEED_SET_SCRIPT,
                    List.of(redisFeedKey, redisFeedGenKey),
                    obj,
                    String.valueOf(expectedGeneration),
                    String.valueOf(feedTtlSeconds));
            return Long.valueOf(1L).equals(res);
        } catch (Exception e) {
            throw new DownstreamServiceException("Failed to write Redis feed", e);
        }
    }

    @Override
    public void invalidateFeed() {
        try {
            redisTemplate.opsForValue().increment(redisFeedGenKey);
            redisTemplate.delete(redisFeedKey);
        } catch (Exception e) {
            throw new DownstreamServiceException("Failed to invalidate Redis feed", e);
        }
    }

    @Override
    public void writePropertyDetailedDTO(RedisPropertyDetailedDTO dto) {
        try {
            String obj = objectMapper.writeValueAsString(dto);
            long version = dto.getDataVersion() != null ? dto.getDataVersion() : 0L;
            redisTemplate.execute(
                    VERSIONED_PROPERTY_SET_SCRIPT,
                    List.of(redisPropertyKey + dto.getPropertyId(), redisPropertyVersionKey + dto.getPropertyId()),
                    obj,
                    String.valueOf(version),
                    String.valueOf(propertyTtlSeconds));
        } catch (Exception e) {
            throw new DownstreamServiceException("Failed to write property " + dto.getPropertyId() + " to Redis", e);
        }
    }

    @Override
    public boolean deletePropertyById(UUID propertyId) {
        return deletePropertyById(propertyId, null);
    }

    @Override
    public boolean deletePropertyById(UUID propertyId, Long aggregateVersion) {
        try {
            Long deleted = redisTemplate.execute(
                    DELETE_WITH_TOMBSTONE_SCRIPT,
                    List.of(redisPropertyKey + propertyId, redisPropertyVersionKey + propertyId),
                    aggregateVersion != null ? String.valueOf(aggregateVersion) : "");
            return deleted != null && deleted > 0;
        } catch (Exception e) {
            throw new DownstreamServiceException("Failed to delete property " + propertyId + " from Redis", e);
        }
    }
}
