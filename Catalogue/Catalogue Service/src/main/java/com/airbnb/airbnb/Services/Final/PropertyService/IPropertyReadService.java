package com.airbnb.airbnb.Services.Final.PropertyService;

import com.airbnb.airbnb.DTO.HostDTO.HostPropertyDashboardResDTO;
import com.airbnb.airbnb.DTO.HostDTO.HostPropertyDetailedDashboardResDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.InterservicePropertyDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisFeedDTO;
import com.airbnb.airbnb.DTO.SearchPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserPropertyDTO;

import java.util.List;
import java.util.UUID;

public interface IPropertyReadService {

    public List<HostPropertyDashboardResDTO> getPropertiesByHostId(UUID hostId);

    public HostPropertyDetailedDashboardResDTO getPropertyDetailsById(UUID hostId,UUID propertyId);

    public List<RedisFeedDTO> getPropertyFeed();

    public UserDetailedPropertyDTO getPropertyByIdForUser(UUID propertyId);

    public List<UserPropertyDTO> searchProperty(SearchPropertyDTO dto);

    public InterservicePropertyDTO getPropertyByIdForInterserviceCommunication(UUID propertyId);
    }
