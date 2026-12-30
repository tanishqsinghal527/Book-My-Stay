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

    private RegistrationStatusEnums getRegistrationStatusEnums(UUID registrationId){
       return registrationStepStatusService.getRegistrationStatusEnums(registrationId);
    }

    // ----------------
    //    Host Functions
    //  ---------------

    // All host details are taken from repo only.
    @Override
    public List<HostPropertyDashboardResDTO> getPropertiesByHostId(UUID hostId) {
        List<PropertyEntity> properties=propertyRepository.findByHostId(hostId)
                .orElseThrow(()->new NotFoundException("No property found for hostId: "+hostId));
        List<HostPropertyDashboardResDTO> hostPropertyDashboardRes=new ArrayList<>();
        for(PropertyEntity property:properties){
            RegistrationStatusEnums propertyRegistrationStatus=getRegistrationStatusEnums(property.getId());
            HostPropertyDashboardResDTO hostPropertyDashboardResDTO=hostMapper.toHostPropertyDashboardResDTO(property,propertyRegistrationStatus);
            hostPropertyDashboardRes.add(hostPropertyDashboardResDTO);
        }
        return hostPropertyDashboardRes;
    }

    @Override
    public HostPropertyDetailedDashboardResDTO getPropertyDetailsById(UUID hostId,UUID propertyId) {
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("No Property found with id: "+propertyId));
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        List<RoomEntity> rooms=property.getRooms();
        HashMap<UUID,RegistrationStatusEnums> roomRegistrationStatus=new HashMap<>();
        for(RoomEntity room: rooms){
            RegistrationStatusEnums status=getRegistrationStatusEnums(room.getId());
            roomRegistrationStatus.put(room.getId(),status);
        }
        return  hostMapper.toHostPropertyDetailedDashboardResDTO(property,roomRegistrationStatus);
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
        RedisPropertyDetailedDTO property=getRedisPropertyDetailsById(propertyId);
       //TODO: get hostName
        if(property !=null){
            log.info("cache hit");
            return userMapper.toUserDetailedPropertyDTO(property,"hostName");
        }
        log.info("Cache miss");
        PropertyEntity property1=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property with id: "+propertyId+" not found"));
        if(property1.getPropertyVerificationStatus()!=VerificationStatusEnums.VERIFIED || property1.getPropertyStatus()!= ActiveStatusEnums.ACTIVE){
            throw  new NotFoundException("Property not exist for booking");
        }
        addToKafka(property1);
        //TODO: get hostName
       return userMapper.toUserDetailedPropertyDTO(property1,"hostname");
    }

    private void addToKafka(PropertyEntity property){
        if(property.getPropertyStatus()== ActiveStatusEnums.ACTIVE && property.getPropertyVerificationStatus()== VerificationStatusEnums.VERIFIED){
            log.info("adding property with id: "+property.getId()+" to kafka ");
            kafkaProducer.addToRedisPublisher(property.getId());
        }
    }

    // UserPropertyDTO for dashboard will either come in search property or in field, so no need to make separate method
    private UserPropertyDTO userPropertyDTO(UUID propertyId){
        RedisPropertyDetailedDTO property=getRedisPropertyDetailsById(propertyId);
        //TODO: get hostName
        if(property !=null){
            log.info("cache hit for property with id: "+property.getPropertyId());
            return userMapper.toUserPropertyDTO(property);
        }
        log.info("cache miss for property with id:"+propertyId);
        PropertyEntity property1=propertyRepository.findById(propertyId).orElse(null);

        if(property1==null || property1.getPropertyVerificationStatus()!=VerificationStatusEnums.VERIFIED
                || property1.getPropertyStatus()!= ActiveStatusEnums.ACTIVE){
            log.info("hi i am here");
            return null;
        }
        log.info("property details are {} {}",property1.getPropertyStatus(),property1.getPropertyVerificationStatus());
        addToKafka(property1);
        //TODO: get hostName
        return userMapper.toUserPropertyDTO(property1);
    }

    @Override
    public List<UserPropertyDTO> searchProperty(SearchPropertyDTO dto) {
        log.info("req came");
        List<UUID> propertyIds=elasticSearchService.searchProperty(dto);
        if(propertyIds==null){
            return List.of();
        }
        log.info("property with id's: "+propertyIds+" found in elastic search");
        List<UserPropertyDTO> properties=new ArrayList<>();
        for(UUID propertyId:propertyIds){
           UserPropertyDTO propertyDTO=userPropertyDTO(propertyId);
           if(propertyDTO!=null){
               properties.add(propertyDTO);
           }
        }
        log.info("List {}",properties);
        return properties;
    }

    public InterservicePropertyDTO getPropertyByIdForInterserviceCommunication(UUID propertyId){
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElse(null);
        if(property==null){
            return null;
        }
        RegistrationStatusEnums propertyRegistrationStatus=registrationStepStatusService.getRegistrationStatusEnums(propertyId);
        if(propertyRegistrationStatus!=RegistrationStatusEnums.COMPLETED){
            return null;
        }
        HashMap<UUID,RegistrationStatusEnums> map=new HashMap<>();
        for(RoomEntity room : property.getRooms()){
            RegistrationStatusEnums roomRegistrationStatus=registrationStepStatusService.getRegistrationStatusEnums(room.getId());
            map.put(room.getId(),roomRegistrationStatus);
        }
        return interserviceRoomMapper.toInterservicePropertyDTO(property,map);
    }
}
