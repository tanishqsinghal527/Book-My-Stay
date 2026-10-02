package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.IStep;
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
        RegistrationStepEnums step= RegistrationStepEnums.valueOf(context.get("currStepName").toString());
        UUID propertyId=UUID.fromString(context.get("propertyId").toString());
        UUID roomId=UUID.fromString(context.get("roomId").toString());
        RegistrationStepStatusEntity currRegistrationStep=registrationStepStatusRepository
                .findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
                        RegistrationTypeEnums.ROOM,
                        roomId,
                        step,
                        propertyId)
                .orElseThrow(()->new NotFoundException("Not able to add new property. Please try again later."));
        if(currRegistrationStep.getRegistrationStepStatusEnum()== RegistrationStepStatusEnums.COMPLETED){
            return "false";
        }
        return "true";
    }
}
