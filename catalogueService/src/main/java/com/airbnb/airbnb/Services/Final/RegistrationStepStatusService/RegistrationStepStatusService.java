package com.airbnb.airbnb.Services.Final.RegistrationStepStatusService;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.*;
import com.airbnb.airbnb.Exceptions.Exception.ConflictException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Repository.WriteRepositories.RegistrationStepStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationStepStatusService implements IRegistrationStepStatusService {

    private static final Map<RegistrationStepEnums, Integer> PROPERTY_STEP_ORDER = Map.of(
            RegistrationStepEnums.ADD_NEW_PROPERTY, 0,
            RegistrationStepEnums.TYPE, 1,
            RegistrationStepEnums.BASIC_DETAILS, 2,
            RegistrationStepEnums.ADDRESS, 3,
            RegistrationStepEnums.AMENITIES, 4,
            RegistrationStepEnums.IMAGES, 5
    );

    private static final Map<RegistrationStepEnums, Integer> ROOM_STEP_ORDER = Map.of(
            RegistrationStepEnums.ADD_NEW_ROOM, 0,
            RegistrationStepEnums.TYPE, 1,
            RegistrationStepEnums.BASIC_DETAILS, 2,
            RegistrationStepEnums.ACCOMMODATION_DETAILS, 3,
            RegistrationStepEnums.AMENITIES, 4,
            RegistrationStepEnums.IMAGES, 5,
            RegistrationStepEnums.PRICE, 6
    );

    private final RegistrationStepStatusRepository registrationStepStatusRepository;

    private int stepOrder(RegistrationStepStatusEntity entity) {
        Map<RegistrationStepEnums, Integer> orderMap =
                entity.getRegistrationType() == RegistrationTypeEnums.ROOM ? ROOM_STEP_ORDER : PROPERTY_STEP_ORDER;
        return orderMap.getOrDefault(entity.getRegistrationStep(), Integer.MAX_VALUE);
    }

    @Override
    public RegistrationStepEnums getNextRegistrationStep(UUID registrationId) {
        List<RegistrationStepStatusEntity> steps = registrationStepStatusRepository.findByRegistrationId(registrationId);
        if (steps == null || steps.isEmpty()) {
            throw new NotFoundException("No registration step found with registration id : " + registrationId);
        }
        boolean cancelled = steps.stream()
                .anyMatch(s -> s.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.CANCELLED);
        if (cancelled) {
            throw new ConflictException("Registration with id " + registrationId + " has been cancelled");
        }

        List<RegistrationStepStatusEntity> inProgressSteps = steps.stream()
                .filter(s -> s.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.IN_PROGRESS)
                .sorted(Comparator.comparingInt(this::stepOrder))
                .toList();
        if (!inProgressSteps.isEmpty()) {
            return inProgressSteps.get(0).getRegistrationStep();
        }

        List<RegistrationStepStatusEntity> notStartedSteps = steps.stream()
                .filter(s -> s.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.NOT_STARTED)
                .sorted(Comparator.comparingInt(this::stepOrder))
                .toList();
        if (!notStartedSteps.isEmpty()) {
            return notStartedSteps.get(0).getRegistrationStep();
        }
        return RegistrationStepEnums.ALL_STEPS_COMPLETED;
    }

    private RegistrationStatusEnums resolveStatusFromSteps(List<RegistrationStepStatusEntity> steps) {
        boolean hasIncomplete = false;
        for (RegistrationStepStatusEntity entity : steps) {
            // Strict precedence: CANCELLED overrides any IN_PROGRESS/NOT_STARTED/COMPLETED rows (C09)
            if (entity.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.CANCELLED) {
                return RegistrationStatusEnums.CANCELLED;
            }
            if (entity.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.IN_PROGRESS
                    || entity.getRegistrationStepStatusEnum() == RegistrationStepStatusEnums.NOT_STARTED) {
                hasIncomplete = true;
            }
        }
        return hasIncomplete ? RegistrationStatusEnums.NOT_COMPLETED : RegistrationStatusEnums.COMPLETED;
    }

    @Override
    public RegistrationStatusEnums getRegistrationStatusEnums(UUID registrationId) {
        List<RegistrationStepStatusEntity> registrationStepStatus = registrationStepStatusRepository
                .findByRegistrationId(registrationId);
        if (registrationStepStatus == null || registrationStepStatus.isEmpty()) {
            throw new NotFoundException("registration for id: " + registrationId + " has not started yet");
        }
        return resolveStatusFromSteps(registrationStepStatus);
    }

    @Override
    public Map<UUID, RegistrationStatusEnums> getRegistrationStatusesByIds(java.util.Collection<UUID> registrationIds) {
        Map<UUID, RegistrationStatusEnums> result = new java.util.HashMap<>();
        if (registrationIds == null || registrationIds.isEmpty()) {
            return result;
        }
        List<RegistrationStepStatusEntity> allSteps = registrationStepStatusRepository.findByRegistrationIdIn(registrationIds);
        Map<UUID, List<RegistrationStepStatusEntity>> grouped = new java.util.HashMap<>();
        for (RegistrationStepStatusEntity step : allSteps) {
            grouped.computeIfAbsent(step.getRegistrationId(), k -> new java.util.ArrayList<>()).add(step);
        }
        for (UUID id : registrationIds) {
            List<RegistrationStepStatusEntity> steps = grouped.get(id);
            if (steps != null && !steps.isEmpty()) {
                result.put(id, resolveStatusFromSteps(steps));
            }
        }
        return result;
    }
}
