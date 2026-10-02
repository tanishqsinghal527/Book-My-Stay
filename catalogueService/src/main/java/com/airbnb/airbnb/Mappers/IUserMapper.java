package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.DTO.RedisDTOS.RedisDetailedRoomDTO;
import com.airbnb.airbnb.DTO.RedisDTOS.RedisPropertyDetailedDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedPropertyDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserDetailedRoomDTO;
import com.airbnb.airbnb.DTO.UserDashBoard.UserPropertyDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;

public interface IUserMapper {

    public UserDetailedRoomDTO toUserDetailedRoomDTO(RedisDetailedRoomDTO dto);

    public UserPropertyDTO toUserPropertyDTO(RedisPropertyDetailedDTO dto);

    public UserDetailedPropertyDTO toUserDetailedPropertyDTO(RedisPropertyDetailedDTO dto,String hostName);

    //------------------------
    //   Map from Entities
    //-----------------------

    public UserPropertyDTO toUserPropertyDTO(PropertyEntity property);

    public UserDetailedPropertyDTO toUserDetailedPropertyDTO(PropertyEntity property, String hostName);

    public UserDetailedRoomDTO toUserDetailedRoomDTO(RoomEntity room);
}
