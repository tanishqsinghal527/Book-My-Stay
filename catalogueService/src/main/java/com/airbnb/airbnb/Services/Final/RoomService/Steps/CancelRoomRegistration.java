package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@RequiredArgsConstructor
@Service
@Slf4j
public class CancelRoomRegistration implements IRoomSteps {

    private final RegistrationStepStatusRepository registrationStepStatusRepository;
    private final IRegistrationStepStatusService registrationStepStatusService;
    private final RoomRepository roomRepository;
    private final PropertyRepository propertyRepository;
    private final ImageCleanupService imageCleanupService;
    private final OutboxService outboxService;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        UUID registrationId = (UUID) context.get("registrationId");
        UUID hostId = (UUID) context.get("hostId");
        RoomEntity room = roomRepository.findById(registrationId)
                .orElseThrow(() -> new NotFoundException("room with registrationId : " + registrationId + " not found"));
        if (!room.getProperty().getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this room");
        }

        List<RegistrationStepStatusEntity> lockedSteps = registrationStepStatusRepository
                .findForUpdateByRegistrationId(registrationId);
        if (lockedSteps == null || lockedSteps.isEmpty()) {
            throw new NotFoundException("Registration for room with id: " + registrationId + " has not started yet.");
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

        Set<String> imagePublicIds = imageCleanupService.collectRoomImagePublicIds(room);

        for (RegistrationStepStatusEntity entity : lockedSteps) {
            if (entity.getRegistrationType() == RegistrationTypeEnums.ROOM) {
                entity.setRegistrationStepStatusEnum(RegistrationStepStatusEnums.CANCELLED);
                registrationStepStatusRepository.save(entity);
            }
        }
        PropertyEntity property = room.getProperty();
        property.getRooms().remove(room);
        propertyRepository.save(property);
        roomRepository.delete(room);

        for (String publicId : imagePublicIds) {
            outboxService.enqueueImageDeletion(publicId);
        }
        return "Registration Cancelled Successfully";
    }
}
