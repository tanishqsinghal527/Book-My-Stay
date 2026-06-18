package com.airbnb.airbnb.Mappers;


import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.ClassifierTypeEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class RegistrationStepStatusMapper implements IRegistrationStepStatusMapper {

    @Override
    public RegistrationStepStatusEntity toRegistrationStepStatusEntity( ClassifierTypeEnums classifierTypeEnums, UUID classifierId, RegistrationTypeEnums registrationType,
                                                                       UUID RegistrationId,
                                                                       RegistrationStepEnums registrationStep,
                                                                       RegistrationStepStatusEnums registrationStepStatusEnum){
        return RegistrationStepStatusEntity.builder()
                .classifierTypeEnums(classifierTypeEnums)
                .classifierId(classifierId)
                .registrationType(registrationType)
                .registrationId(RegistrationId)
                .registrationStep(registrationStep)
                .registrationStepStatusEnum(registrationStepStatusEnum)
                .build();
    }
}
