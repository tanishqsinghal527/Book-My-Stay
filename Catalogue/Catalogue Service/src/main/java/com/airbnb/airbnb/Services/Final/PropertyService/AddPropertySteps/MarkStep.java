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
public class MarkStep implements IStep {

    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId=(UUID) map.get("propertyId");
        UUID hostId=(UUID) map.get("hostId");
        RegistrationStepEnums step=RegistrationStepEnums.valueOf(map.get("currStepName").toString());
        RegistrationStepStatusEntity currRegistrationStep=registrationStepStatusRepository.findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.PROPERTY,
                        propertyId,
                        step,
                        hostId)
                .orElseThrow(()->new NotFoundException("This IStep is Not found. Complete prev IStep first"));
        RegistrationStepStatusEnums stepStatus=RegistrationStepStatusEnums.valueOf(map.get("stepStatus").toString());
        currRegistrationStep.setRegistrationStepStatusEnum(stepStatus);
        registrationStepStatusRepository.save(currRegistrationStep);
        return true;
    }

}
