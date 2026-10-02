package com.airbnb.airbnb.Services.Final.RegistrationStepStatusService;

import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;

import java.util.UUID;

public interface IRegistrationStepStatusService {

    public RegistrationStepEnums getNextRegistrationStep(UUID registrationId);

    public RegistrationStatusEnums getRegistrationStatusEnums(UUID registrationId);
}
