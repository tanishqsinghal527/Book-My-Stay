package com.airbnb.airbnb.Services.Final.RedisService;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Mappers.IFeedMapper;
import com.airbnb.airbnb.Mappers.IRedisMapper;
import com.airbnb.airbnb.Repository.ReadRepositories.IRedisReadRepository;
import com.airbnb.airbnb.Repository.ReadRepositories.IRedisWriteRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisService implements IRedisService {

    private static final int FEED_LIMIT = 20;

    private final IRedisReadRepository redisReadRepository;
    private final IRedisWriteRepository redisWriteRepository;
    private final PropertyRepository propertyRepository;
    private final IRedisMapper redisMapper;
    private final IFeedMapper feedMapper;
    private final Object feedLock = new Object();

    @Override
    public RedisPropertyDetailedDTO getPropertyById(UUID propertyId) {
        return redisReadRepository.findPropertyById(propertyId);
    }

    @Override
    public java.util.Map<UUID, RedisPropertyDetailedDTO> getPropertiesByIds(List<UUID> propertyIds) {
        return redisReadRepository.findPropertiesByIds(propertyIds);
    }

    @Transactional(readOnly = true)
    @Override
    public void writeByPropertyId(UUID propertyId) {
        PropertyEntity property = propertyRepository.findById(propertyId).orElse(null);
        if (property == null
                || property.getPropertyVerificationStatus() != VerificationStatusEnums.VERIFIED
                || property.getPropertyStatus() != ActiveStatusEnums.ACTIVE) {
            log.info("Skipping cache write for ineligible or deleted property {}; evicting cache entry", propertyId);
            redisWriteRepository.deletePropertyById(propertyId);
            return;
        }
        RedisPropertyDetailedDTO dto = redisMapper.toRedisPropertyDetailedDTO(property);
        if (dto == null || dto.getRooms() == null || dto.getRooms().isEmpty()) {
            log.info("Skipping cache write for property {} with no active verified rooms; evicting cache entry", propertyId);
            redisWriteRepository.deletePropertyById(propertyId);
            return;
        }
        RedisPropertyDetailedDTO existing = redisReadRepository.findPropertyById(propertyId);
        if (existing != null && existing.getDataVersion() != null && dto.getDataVersion() != null
                && dto.getDataVersion() < existing.getDataVersion()) {
            log.info("Skipping stale Redis cache write for property {} (incoming v{} < cached v{})",
                    propertyId, dto.getDataVersion(), existing.getDataVersion());
            return;
        }
        redisWriteRepository.writePropertyDetailedDTO(dto);
    }

    @Override
    public void deletePropertyById(UUID propertyId) {
        deletePropertyById(propertyId, null);
    }

    @Override
    public void deletePropertyById(UUID propertyId, Long aggregateVersion) {
        boolean isDeleted = redisWriteRepository.deletePropertyById(propertyId, aggregateVersion);
        log.info("Redis cache evicted for property {} (version={}): {}", propertyId, aggregateVersion, isDeleted);
    }

    @Override
    public void invalidateFeed() {
        redisWriteRepository.invalidateFeed();
    }

    private List<RedisFeedDTO> buildFeedFromDatabase() {
        List<PropertyEntity> properties = propertyRepository.findTopRatedVerifiedActiveProperties(PageRequest.of(0, FEED_LIMIT));
        List<RedisFeedDTO> feedDTO = new ArrayList<>();
        for (PropertyEntity property : properties) {
            RedisFeedDTO dto = feedMapper.toRedisFeedDTO(property);
            if (dto != null) {
                feedDTO.add(dto);
            }
        }
        return feedDTO;
    }

    @Scheduled(  // cron means at 12:01 AM generate feed
            cron = "0 1 0 * * *",
            zone = "Asia/Kolkata"
    )
    @Override
    @Transactional(readOnly = true)
    public void generateFeed() {
        long generation = safeCurrentFeedGeneration();
        List<RedisFeedDTO> feedDTO = buildFeedFromDatabase();
        try {
            redisWriteRepository.saveFeedIfGenerationMatches(feedDTO, generation);
        } catch (Exception e) {
            log.warn("Failed to store scheduled feed in Redis: {}", e.getMessage());
        }
    }

    private long safeCurrentFeedGeneration() {
        try {
            return redisWriteRepository.currentFeedGeneration();
        } catch (Exception e) {
            return 0L;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<RedisFeedDTO> getFeed() {
        List<RedisFeedDTO> cached = redisReadRepository.getFeed();
        if (cached != null) {
            return cached;
        }
        synchronized (feedLock) {
            cached = redisReadRepository.getFeed();
            if (cached != null) {
                return cached;
            }
            long generation = safeCurrentFeedGeneration();
            List<RedisFeedDTO> regenerated = buildFeedFromDatabase();
            try {
                redisWriteRepository.saveFeedIfGenerationMatches(regenerated, generation);
            } catch (Exception e) {
                log.warn("Redis unavailable while saving regenerated feed; returning DB result: {}", e.getMessage());
            }
            return regenerated;
        }
    }
}
