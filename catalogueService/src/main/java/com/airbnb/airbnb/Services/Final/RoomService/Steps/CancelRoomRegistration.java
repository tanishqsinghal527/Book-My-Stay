package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Slf4j
public class CancelRoomRegistration implements IRoomSteps {

    private final RegistrationStepStatusRepository registrationStepStatusRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final RoomRepository roomRepository;
    private final PropertyRepository propertyRepository;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID registrationId=(UUID)context.get("registrationId");
        UUID hostId=(UUID) context.get("hostId");
        RoomEntity room=roomRepository.findById(registrationId)
                .orElseThrow(()->new NotFoundException("room with registrationId : "+registrationId+"not found"));
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this room");
        }

        RegistrationStatusEnums registrationStatusEnums=registrationStepStatusService.getRegistrationStatusEnums(registrationId);
        log.info("{}",registrationStatusEnums);
        if(registrationStatusEnums== RegistrationStatusEnums.COMPLETED){
            log.info("registration is completed so cant cancel it");
            return "false";
        }
        if(registrationStatusEnums == RegistrationStatusEnums.CANCELLED){
            log.info("registration is already cancelled");
            return "already cancelled";
        }
        log.info("COME HERE ");
        List<RegistrationStepStatusEntity> entities= registrationStepStatusRepository.findByRegistrationIdAndRegistrationType(registrationId, RegistrationTypeEnums.ROOM);
        if(entities==null || entities.isEmpty()){
            log.info("Registration for room with id: {} has not started yet.",registrationId);
            return "Registration for room with id: "+registrationId+" has not started yet.";
        }
        for(RegistrationStepStatusEntity entity:entities){
            entity.setRegistrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED);
            registrationStepStatusRepository.save(entity);
        }
        PropertyEntity property=room.getProperty();
        property.getRooms().remove(room);
        propertyRepository.save(property);
        roomRepository.delete(room);
        return "Registration Cancelled Successfully";
    }
}
