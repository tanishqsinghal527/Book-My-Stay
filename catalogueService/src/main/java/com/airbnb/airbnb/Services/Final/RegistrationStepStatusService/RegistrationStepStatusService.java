package com.airbnb.airbnb.Services.Final.RegistrationStepStatusService;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.*;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.weaver.ast.Not;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationStepStatusService implements IRegistrationStepStatusService {

    private  final RegistrationStepStatusRepository registrationStepStatusRepository;


    @Override
    public RegistrationStepEnums getNextRegistrationStep(UUID registrationId){
        long count=registrationStepStatusRepository.countByRegistrationId(registrationId);
        if(count==0){
            throw new NotFoundException("No registration step found with registration id : "+registrationId);
        }
        List<RegistrationStepStatusEntity> inProgressSteps=registrationStepStatusRepository.findByRegistrationIdAndRegistrationStepStatusEnum(registrationId,RegistrationStepStatusEnums.IN_PROGRESS);
        if(inProgressSteps!=null && !inProgressSteps.isEmpty()){
            return inProgressSteps.get(0).getRegistrationStep();
        }
        List<RegistrationStepStatusEntity> notStartedSteps=registrationStepStatusRepository.findByRegistrationIdAndRegistrationStepStatusEnum(registrationId,RegistrationStepStatusEnums.NOT_STARTED);
        if(notStartedSteps!=null && !notStartedSteps.isEmpty()){
            return notStartedSteps.get(0).getRegistrationStep();
        }
        return RegistrationStepEnums.ALL_STEPS_COMPLETED;
    }

    @Override
    public RegistrationStatusEnums getRegistrationStatusEnums(UUID registrationId){
        List<RegistrationStepStatusEntity> registrationStepStatus=registrationStepStatusRepository
                .findByRegistrationId(registrationId);
        if(registrationStepStatus==null || registrationStepStatus.isEmpty()){
            throw new NotFoundException("registration for id: "+registrationId+"has not started yet");
        }
        for(RegistrationStepStatusEntity entity:registrationStepStatus){
            if(entity.getRegistrationStepStatusEnum()==RegistrationStepStatusEnums.CANCELLED){
                return RegistrationStatusEnums.CANCELLED;
            }
            if(entity.getRegistrationStepStatusEnum()==RegistrationStepStatusEnums.IN_PROGRESS
                    || entity.getRegistrationStepStatusEnum()==RegistrationStepStatusEnums.NOT_STARTED){
                return RegistrationStatusEnums.NOT_COMPLETED;
            }
        }
        return RegistrationStatusEnums.COMPLETED;
    }

}
