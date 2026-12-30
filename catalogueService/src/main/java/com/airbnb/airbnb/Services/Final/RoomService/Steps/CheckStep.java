package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class CheckStep implements IRoomSteps {

    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        RegistrationStepEnums step = RegistrationStepEnums.valueOf(context.get("currStepName").toString());
        UUID propertyId = UUID.fromString(context.get("propertyId").toString());
        UUID roomId = UUID.fromString(context.get("roomId").toString());
        RegistrationStepStatusEntity currRegistrationStep = registrationStepStatusRepository
                .findForUpdateByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.ROOM,
                        roomId,
                        step,
                        propertyId)
                .orElseThrow(() -> new NotFoundException("Registration step " + step + " not found. Complete previous step first."));
        if (currRegistrationStep.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.CANCELLED) {
            throw new ConflictException("Room registration has been cancelled and cannot be resumed.");
        }
        if (currRegistrationStep.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.COMPLETED) {
            return "false";
        }
        if (currRegistrationStep.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.IN_PROGRESS) {
            throw new ConflictException("Registration step " + step + " is already in progress.");
        }
        return "true";
    }
}
