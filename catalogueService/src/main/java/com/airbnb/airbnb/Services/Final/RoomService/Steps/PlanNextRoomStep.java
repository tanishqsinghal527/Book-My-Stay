package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.*;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class PlanNextRoomStep implements IRoomSteps{

    private final HashMap<RegistrationStepEnums,RegistrationStepEnums> nextRoomStep;
    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    @Transactional
    @Override
    public String execute(HashMap<String, Object> context) {
        RegistrationStepEnums nextRegistrationStepEnum = getNextRoomStep((RegistrationStepEnums) context.get("currStepName"));
        if (nextRegistrationStepEnum == null) {
            return "";
        }
        UUID roomId = (UUID) context.get("roomId");
        UUID propertyId = (UUID) context.get("propertyId");
        boolean exists = registrationStepStatusRepository
                .findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.ROOM,
                        roomId,
                        nextRegistrationStepEnum,
                        propertyId)
                .isPresent();
        if (exists) {
            return "";
        }
        RegistrationStepStatusEntity nextRegistrationStep = RegistrationStepStatusEntity.builder()
                .classifierTypeEnums(ClassifierTypeEnums.PROPERTY)
                .classifierId(propertyId)
                .registrationType(RegistrationTypeEnums.ROOM)
                .registrationId(roomId)
                .registrationStep(nextRegistrationStepEnum)
                .registrationStepStatusEnum(RegistrationStepStatusEnums.NOT_STARTED)
                .build();
        registrationStepStatusRepository.save(nextRegistrationStep);
        return "";
    }

    public RegistrationStepEnums getNextRoomStep(RegistrationStepEnums currStep){
        return nextRoomStep.get(currStep);
    }
}
