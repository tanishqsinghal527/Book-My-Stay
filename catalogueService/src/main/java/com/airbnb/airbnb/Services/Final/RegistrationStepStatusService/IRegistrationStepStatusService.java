package com.airbnb.airbnb.Services.Final.RegistrationStepStatusService;

import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface IRegistrationStepStatusService {

    public RegistrationStepEnums getNextRegistrationStep(UUID registrationId);

    public RegistrationStatusEnums getRegistrationStatusEnums(UUID registrationId);

    default Map<UUID, RegistrationStatusEnums> getRegistrationStatusesByIds(Collection<UUID> registrationIds) {
        Map<UUID, RegistrationStatusEnums> result = new java.util.HashMap<>();
        if (registrationIds != null) {
            for (UUID id : registrationIds) {
                result.put(id, getRegistrationStatusEnums(id));
            }
        }
        return result;
    }
}
