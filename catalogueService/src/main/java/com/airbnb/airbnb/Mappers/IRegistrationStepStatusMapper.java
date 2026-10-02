package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.ClassifierTypeEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;

import java.util.UUID;

public interface IRegistrationStepStatusMapper {

    public RegistrationStepStatusEntity toRegistrationStepStatusEntity(ClassifierTypeEnums classifierTypeEnums, UUID classifierId, RegistrationTypeEnums registrationType,
                                                                       UUID RegistrationId,
                                                                       RegistrationStepEnums registrationStep,
                                                                       RegistrationStepStatusEnums registrationStepStatusEnum);
}
