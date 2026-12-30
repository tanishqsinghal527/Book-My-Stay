package com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationService implements IVerificationService {

    private final IRegistrationStepStatusService registrationStepStatusService;
    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final IActiveStatusService activeStatusService;

    @Override
    @Transactional
    public void changePropertyVerificationStatus(UUID propertyId, VerificationStatusEnums status){
        log.info("changing verification status to: {} ",status);
        PropertyEntity property=propertyRepository.findById(propertyId)
                .orElseThrow(()->new NotFoundException("Property with Id: "+propertyId +" not found"));
        if(status==property.getPropertyVerificationStatus()){
            return;
        }
        RegistrationStatusEnums registrationStatus= registrationStepStatusService.getRegistrationStatusEnums(propertyId);
        if(registrationStatus!=RegistrationStatusEnums.COMPLETED){
            throw new InvalidException("complete registration first. after that only property can be verified");
        }

        property.setPropertyVerificationStatus(status);
        property.bumpVersion();
        propertyRepository.save(property);
        if(status!=VerificationStatusEnums.VERIFIED){
            activeStatusService.updatePropertyStatus(property.getHostId(),propertyId, ActiveStatusEnums.INACTIVE);
        }
    }

    @Override
    @Transactional
    public String changeRoomVerificationStatus(UUID roomId, VerificationStatusEnums verificationStatus){
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()-> new NotFoundException("room with id: "+roomId +" not found"));
        RegistrationStatusEnums registrationStatus=registrationStepStatusService.getRegistrationStatusEnums(roomId);
        if(registrationStatus!=RegistrationStatusEnums.COMPLETED){
            throw new InvalidException("complete registration first");
        }
        if(room.getRoomVerificationStatus()==verificationStatus){
            return "room already: "+verificationStatus;
        }
        room.setRoomVerificationStatus(verificationStatus);
        if (room.getProperty() != null) {
            room.getProperty().bumpVersion();
            propertyRepository.save(room.getProperty());
        }
        roomRepository.save(room);
        if(verificationStatus!= VerificationStatusEnums.VERIFIED){
            activeStatusService.changeRoomActiveStatusByRoomId(room.getProperty().getHostId(),roomId,ActiveStatusEnums.INACTIVE);
        }
        return "Updated successfully";
    }

}
