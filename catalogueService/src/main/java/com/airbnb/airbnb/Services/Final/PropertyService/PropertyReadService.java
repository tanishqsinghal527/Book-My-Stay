package com.airbnb.airbnb.Services.Final.PropertyService;

import com.airbnb.airbnb.DTO.HostDTO.HostPropertyDashboardResDTO;
import com.airbnb.airbnb.DTO.HostDTO.HostPropertyDetailedDashboardResDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterservicePropertyDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.DTO.SearchPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserPropertyDTO;
import com.airbnb.airbnb.Entities.*;
import com.airbnb.airbnb.Enums.*;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Gateway.AuthServiceGateway;
import com.airbnb.airbnb.Mappers.HostMapper;
import com.airbnb.airbnb.Mappers.IInterserviceRoomMapper;
import com.airbnb.airbnb.Mappers.UserMapper;
import com.airbnb.airbnb.Producers.KafkaProducer;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Services.Final.ElasticSearchService.ElasticSearchService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import com.airbnb.airbnb.Services.Final.RedisService.IRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Slf4j
public class PropertyReadService implements IPropertyReadService {

    private final PropertyRepository propertyRepository;
    private final IRedisService redisService;
    private final HostMapper hostMapper;
    private final ElasticSearchService elasticSearchService;
    private final UserMapper userMapper;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final KafkaProducer kafkaProducer;
    private final IInterserviceRoomMapper interserviceRoomMapper;
    private final AuthServiceGateway authServiceGateway;

    private RegistrationStatusEnums getRegistrationStatusEnums(UUID registrationId){
       return registrationStepStatusService.getRegistrationStatusEnums(registrationId);
    }

    // ----------------
    //    Host Functions
    //  ---------------

    @Override
    public List<HostPropertyDashboardResDTO> getPropertiesByHostId(UUID hostId) {
        List<PropertyEntity> properties = propertyRepository.findByHostId(hostId)
                .orElseThrow(() -> new NotFoundException("No property found for hostId: " + hostId));
        if (properties.isEmpty()) {
            return List.of();
        }
        List<UUID> propertyIds = properties.stream().map(PropertyEntity::getId).toList();
        var statusMap = registrationStepStatusService.getRegistrationStatusesByIds(propertyIds);
        List<HostPropertyDashboardResDTO> hostPropertyDashboardRes = new ArrayList<>();
        for (PropertyEntity property : properties) {
            RegistrationStatusEnums propertyRegistrationStatus = statusMap.get(property.getId());
            if (propertyRegistrationStatus == null) {
                throw new NotFoundException("registration for id: " + property.getId() + " has not started yet");
            }
            hostPropertyDashboardRes.add(hostMapper.toHostPropertyDashboardResDTO(property, propertyRegistrationStatus));
        }
        return hostPropertyDashboardRes;
    }

    @Override
    public HostPropertyDetailedDashboardResDTO getPropertyDetailsById(UUID hostId, UUID propertyId) {
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("No Property found with id: " + propertyId));
        if (!property.getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        List<RoomEntity> rooms = property.getRooms() != null ? property.getRooms() : List.of();
        List<UUID> roomIds = rooms.stream().map(RoomEntity::getId).toList();
        HashMap<UUID, RegistrationStatusEnums> roomRegistrationStatus = new HashMap<>(
                registrationStepStatusService.getRegistrationStatusesByIds(roomIds));
        return hostMapper.toHostPropertyDetailedDashboardResDTO(property, roomRegistrationStatus);
    }

    // ----------------
    //    User Functions
    //  ---------------

    @Override
    public List<RedisFeedDTO> getPropertyFeed() {
        return redisService.getFeed();
    }

    // if no property found in redis than it returns null
    private RedisPropertyDetailedDTO getRedisPropertyDetailsById(UUID propertyId){
        return redisService.getPropertyById(propertyId);
    }

    @Override
    public UserDetailedPropertyDTO getPropertyByIdForUser(UUID propertyId) {
        RedisPropertyDetailedDTO property = getRedisPropertyDetailsById(propertyId);
        if (property != null) {
            boolean eligible = property.getPropertyVerificationStatus() == VerificationStatusEnums.VERIFIED
                    && property.getPropertyStatus() == ActiveStatusEnums.ACTIVE
                    && property.getRooms() != null
                    && property.getRooms().stream().anyMatch(r ->
                    r.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED
                            && r.getActiveStatusEnums() == ActiveStatusEnums.ACTIVE
                            && r.getPricePerNight() > 0);
            if (eligible) {
                log.info("cache hit for property {}", propertyId);
                String hostName = authServiceGateway.getHostDisplayName(property.getHostId());
                return userMapper.toUserDetailedPropertyDTO(property, hostName);
            }
            redisService.deletePropertyById(propertyId);
        }
        log.info("cache miss for property {}", propertyId);
        PropertyEntity property1 = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with id: " + propertyId + " not found"));
        boolean dbEligible = property1.getPropertyVerificationStatus() == VerificationStatusEnums.VERIFIED
                && property1.getPropertyStatus() == ActiveStatusEnums.ACTIVE
                && property1.getRooms() != null
                && property1.getRooms().stream().anyMatch(r ->
                r.getRoomVerificationStatus() == VerificationStatusEnums.VERIFIED
                        && r.getActiveStatusEnums() == ActiveStatusEnums.ACTIVE
                        && r.getPricePerNight() > 0);
        if (!dbEligible) {
            throw new NotFoundException("Property not exist for booking");
        }
        addToKafka(property1);
        String hostName = authServiceGateway.getHostDisplayName(property1.getHostId());
        return userMapper.toUserDetailedPropertyDTO(property1, hostName);
    }

    private void addToKafka(PropertyEntity property) {
        if (property.getPropertyStatus() == ActiveStatusEnums.ACTIVE
                && property.getPropertyVerificationStatus() == VerificationStatusEnums.VERIFIED) {
            try {
                kafkaProducer.addToRedisPublisher(property.getId());
            } catch (Exception e) {
                log.warn("Failed to enqueue cache warm event for property {}: {}", property.getId(), e.getMessage());
            }
        }
    }

    private UserPropertyDTO userPropertyDTO(UUID propertyId) {
        RedisPropertyDetailedDTO property = getRedisPropertyDetailsById(propertyId);
        if (property != null) {
            if (property.getPropertyVerificationStatus() == VerificationStatusEnums.VERIFIED
                    && property.getPropertyStatus() == ActiveStatusEnums.ACTIVE) {
                UserPropertyDTO mapped = userMapper.toUserPropertyDTO(property);
                if (mapped != null) {
                    return mapped;
                }
            }
            redisService.deletePropertyById(propertyId);
        }
        PropertyEntity property1 = propertyRepository.findById(propertyId).orElse(null);
        if (property1 == null
                || property1.getPropertyVerificationStatus() != VerificationStatusEnums.VERIFIED
                || property1.getPropertyStatus() != ActiveStatusEnums.ACTIVE) {
            return null;
        }
        UserPropertyDTO mapped = userMapper.toUserPropertyDTO(property1);
        if (mapped == null) {
            return null;
        }
        addToKafka(property1);
        return mapped;
    }

    @Override
    public List<UserPropertyDTO> searchProperty(SearchPropertyDTO dto) {
        List<UUID> propertyIds = elasticSearchService.searchProperty(dto);
        if (propertyIds == null || propertyIds.isEmpty()) {
            return List.of();
        }
        // Batch Redis reads first, then batch-load only cache misses from MySQL (C10)
        java.util.Map<UUID, RedisPropertyDetailedDTO> cached = redisService.getPropertiesByIds(propertyIds);
        List<UUID> missIds = new ArrayList<>();
        java.util.Map<UUID, UserPropertyDTO> resolved = new HashMap<>();
        for (UUID propertyId : propertyIds) {
            RedisPropertyDetailedDTO hit = cached != null ? cached.get(propertyId) : null;
            if (hit != null) {
                if (hit.getPropertyVerificationStatus() == VerificationStatusEnums.VERIFIED
                        && hit.getPropertyStatus() == ActiveStatusEnums.ACTIVE) {
                    UserPropertyDTO mapped = userMapper.toUserPropertyDTO(hit);
                    if (mapped != null) {
                        resolved.put(propertyId, mapped);
                        continue;
                    }
                }
                redisService.deletePropertyById(propertyId);
            }
            missIds.add(propertyId);
        }
        if (!missIds.isEmpty()) {
            List<PropertyEntity> dbProperties = propertyRepository.findAllById(missIds);
            for (PropertyEntity dbProp : dbProperties) {
                if (dbProp.getPropertyVerificationStatus() == VerificationStatusEnums.VERIFIED
                        && dbProp.getPropertyStatus() == ActiveStatusEnums.ACTIVE) {
                    UserPropertyDTO mapped = userMapper.toUserPropertyDTO(dbProp);
                    if (mapped != null) {
                        resolved.put(dbProp.getId(), mapped);
                        addToKafka(dbProp);
                    }
                }
            }
        }
        // Preserve Elasticsearch hit ordering
        List<UserPropertyDTO> ordered = new ArrayList<>();
        for (UUID propertyId : propertyIds) {
            UserPropertyDTO item = resolved.get(propertyId);
            if (item != null) {
                ordered.add(item);
            }
        }
        return ordered;
    }

    @Override
    public InterservicePropertyDTO getPropertyByIdForInterserviceCommunication(UUID propertyId) {
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with id: " + propertyId + " not found"));
        RegistrationStatusEnums propertyRegistrationStatus = registrationStepStatusService.getRegistrationStatusEnums(propertyId);
        if (propertyRegistrationStatus != RegistrationStatusEnums.COMPLETED) {
            throw new NotFoundException("Property registration not completed for id: " + propertyId);
        }
        List<RoomEntity> rooms = property.getRooms() != null ? property.getRooms() : List.of();
        List<UUID> roomIds = rooms.stream().map(RoomEntity::getId).toList();
        HashMap<UUID, RegistrationStatusEnums> map = new HashMap<>(
                registrationStepStatusService.getRegistrationStatusesByIds(roomIds));
        return interserviceRoomMapper.toInterservicePropertyDTO(property, map);
    }
}
