package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class CancelRegistration implements IStep{

    private final RegistrationStepStatusRepository registrationStepStatusRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final PropertyRepository propertyRepository;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        UUID registrationId=(UUID)(map.get("registrationId"));
        UUID hostId=(UUID) map.get("hostId");
        PropertyEntity property=propertyRepository.findById(registrationId)
                .orElseThrow(()-> new NotFoundException("Registration for property with id: "+registrationId+" has not started yet."));
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        if(registrationStepStatusService.getRegistrationStatusEnums(registrationId)== RegistrationStatusEnums.COMPLETED){
            return false;
        }
        List<RegistrationStepStatusEntity> entities= registrationStepStatusRepository.findByRegistrationIdAndRegistrationType(registrationId,RegistrationTypeEnums.PROPERTY);
        for(RegistrationStepStatusEntity entity:entities){
            entity.setRegistrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED);
            registrationStepStatusRepository.save(entity);
        }
        propertyRepository.delete(property);
        return true;
    }

}
