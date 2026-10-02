package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PropertyCheckStep implements IStep {

// checking weather the curr step exist or not

    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        RegistrationStepEnums step= RegistrationStepEnums.valueOf(map.get("currStepName").toString());
        UUID propertyId=UUID.fromString(map.get("propertyId").toString());
        UUID hostId=UUID.fromString(map.get("hostId").toString());
        RegistrationStepStatusEntity currRegistrationStep=registrationStepStatusRepository.findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.PROPERTY,
                        propertyId,
                        step,
                        hostId)
                .orElseThrow(()->new NotFoundException("Not able to add new property. Please try again later."));
        if(currRegistrationStep.getRegistrationStepStatusEnum()== RegistrationStepStatusEnums.COMPLETED){
            return false;
        }
        return true;
    }
}
