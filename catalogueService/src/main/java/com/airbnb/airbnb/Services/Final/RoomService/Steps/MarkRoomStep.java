package com.airbnb.airbnb.Services.Final.RoomService.Steps;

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

@RequiredArgsConstructor
@Service
public class MarkRoomStep implements IRoomSteps{


    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    @Transactional
    @Override
    public String execute(HashMap<String, Object> context) {
        UUID roomId=(UUID) context.get("roomId");
        UUID propertyId=(UUID) context.get("propertyId");
        RegistrationStepEnums step=RegistrationStepEnums.valueOf(context.get("currStepName").toString());
        RegistrationStepStatusEntity currRegistrationStep=registrationStepStatusRepository.findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.ROOM,
                        roomId,
                        step,
                        propertyId)
                .orElseThrow(()->new NotFoundException("This IStep is Not found. Complete prev IStep first"));
        RegistrationStepStatusEnums stepStatus=RegistrationStepStatusEnums.valueOf(context.get("stepStatus").toString());
        currRegistrationStep.setRegistrationStepStatusEnum(stepStatus);
        registrationStepStatusRepository.save(currRegistrationStep);
        return "";
    }
}
