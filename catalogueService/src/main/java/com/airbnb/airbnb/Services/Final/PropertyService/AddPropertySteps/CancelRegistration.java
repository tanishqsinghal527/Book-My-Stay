package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@RequiredArgsConstructor
@Service
public class CancelRegistration implements IStep {

    private final RegistrationStepStatusRepository registrationStepStatusRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final PropertyRepository propertyRepository;
    private final ImageCleanupService imageCleanupService;
    private final OutboxService outboxService;

    @Override
    @Transactional
    public boolean execute(HashMap<String, Object> map) {
        UUID registrationId = (UUID) map.get("registrationId");
        UUID hostId = (UUID) map.get("hostId");
        PropertyEntity property = propertyRepository.findById(registrationId)
                .orElseThrow(() -> new NotFoundException("Registration for property with id: " + registrationId + " has not started yet."));
        if (!property.getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        List<RegistrationStepStatusEntity> lockedSteps = registrationStepStatusRepository
                .findForUpdateByRegistrationId(registrationId);
        if (lockedSteps == null || lockedSteps.isEmpty()) {
            throw new NotFoundException("Registration for property with id: " + registrationId + " has not started yet.");
        }
        boolean anyCancelled = lockedSteps.stream()
                .anyMatch(s -> s.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.CANCELLED);
        if (anyCancelled) {
            throw new ConflictException("Registration already cancelled.");
        }
        boolean allCompleted = lockedSteps.stream()
                .allMatch(s -> s.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.COMPLETED);
        if (allCompleted) {
            throw new ConflictException("Registration already completed. So can't cancel it.");
        }

        Set<String> imagePublicIds = imageCleanupService.collectPropertyAndRoomImagePublicIds(property);

        for (RegistrationStepStatusEntity entity : lockedSteps) {
            if (entity.getRegistrationType() == RegistrationTypeEnums.PROPERTY) {
                entity.setRegistrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED);
                registrationStepStatusRepository.save(entity);
            }
        }
        propertyRepository.delete(property);

        for (String publicId : imagePublicIds) {
            outboxService.enqueueImageDeletion(publicId);
        }
        return true;
    }
}
