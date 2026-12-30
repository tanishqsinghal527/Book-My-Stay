package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistrationStepStatusRepository extends JpaRepository<RegistrationStepStatusEntity, UUID> {

    Optional<RegistrationStepStatusEntity> findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(RegistrationTypeEnums registrationType, UUID registrationId, RegistrationStepEnums registrationStep,UUID classifierId);

    List<RegistrationStepStatusEntity> findByRegistrationIdAndRegistrationStepStatusEnum(UUID registrationId, RegistrationStepStatusEnums registrationStepStatusEnum);

    List<RegistrationStepStatusEntity> findByRegistrationIdAndRegistrationType(UUID registrationId,RegistrationTypeEnums registrationType);

    List<RegistrationStepStatusEntity> findByRegistrationId(UUID registrationId);

    long countByRegistrationId(UUID registrationId);
}
