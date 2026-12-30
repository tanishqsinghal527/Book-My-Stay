package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;


import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.ClassifierTypeEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlanNextStep implements IStep {

    private final HashMap<RegistrationStepEnums, RegistrationStepEnums> propertyStepMap;
    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        RegistrationStepEnums nextRegistrationStepEnum = getNextPropertyStep(RegistrationStepEnums
                .valueOf(map.get("currStepName").toString()));
        if (nextRegistrationStepEnum == null) {
            return true;
        }
        UUID hostId = (UUID) map.get("hostId");
        UUID propertyId = (UUID) map.get("propertyId");
        boolean exists = registrationStepStatusRepository
                .findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.PROPERTY,
                        propertyId,
                        nextRegistrationStepEnum,
                        hostId)
                .isPresent();
        if (exists) {
            return true;
        }
        RegistrationStepStatusEntity nextRegistrationStep = RegistrationStepStatusEntity.builder()
                .classifierTypeEnums(ClassifierTypeEnums.HOST)
                .classifierId(hostId)
                .registrationType(RegistrationTypeEnums.PROPERTY)
                .registrationId(propertyId)
                .registrationStep(nextRegistrationStepEnum)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.NOT_STARTED)
                .build();
        registrationStepStatusRepository.save(nextRegistrationStep);
        return true;
    }

    public RegistrationStepEnums getNextPropertyStep(RegistrationStepEnums currStep){
        return propertyStepMap.get(currStep);
    }
}
