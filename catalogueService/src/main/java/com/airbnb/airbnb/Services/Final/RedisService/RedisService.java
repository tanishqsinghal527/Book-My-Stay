package com.airbnb.airbnb.Services.Final.RedisService;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Mappers.IFeedMapper;
import com.airbnb.airbnb.Mappers.IRedisMapper;
import com.airbnb.airbnb.Repository.ReadRepositories.IRedisReadRepository;
import com.airbnb.airbnb.Repository.ReadRepositories.IRedisWriteRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private final IRedisReadRepository redisReadRepository;
    private final IRedisWriteRepository redisWriteRepository;
    private final PropertyRepository propertyRepository;
    private final IRedisMapper redisMapper;
    private final IFeedMapper feedMapper;


    // if no property found in redis than it returns null
    @Override
    public RedisPropertyDetailedDTO getPropertyById(UUID propertyId){
        return redisReadRepository.findPropertyById(propertyId);
    }

    @Transactional
    @Override
    public void writeByPropertyId(UUID propertyId){
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property Not found..."));
        RedisPropertyDetailedDTO dto=redisMapper.toRedisPropertyDetailedDTO(property);
        redisWriteRepository.writePropertyDetailedDTO(dto);
    }

    // if property is not in redis than it will return false and not throw any error.
    @Transactional
    @Override
    public void deletePropertyById(UUID propertyId){
        log.info("deleting property");
        boolean isDeleted=redisWriteRepository.deletePropertyById(propertyId);
        log.info("property deleted with id: "+propertyId+": "+isDeleted);
    }

    @Scheduled(  // cron means at 12:01 AM generate feed
            cron = "0 1 0 * * *",
            zone = "Asia/Kolkata"
    )
    private void generateFeed(){
        List<PropertyEntity> properties=propertyRepository.findTopRatedVerifiedActiveProperties();
        List<RedisFeedDTO> feedDTO=new ArrayList<>();
        for(PropertyEntity property : properties){
            RedisFeedDTO dto=feedMapper.toRedisFeedDTO(property);
            feedDTO.add(dto);
        }
        redisWriteRepository.saveFeed(feedDTO);
    }

    public List<RedisFeedDTO> getFeed(){
        return redisReadRepository.getFeed();
    }
}
