package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.RegistrationStepStatusEntity;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistrationStepStatusRepository extends JpaRepository<RegistrationStepStatusEntity, UUID> {

    Optional<RegistrationStepStatusEntity> findByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(RegistrationTypeEnums registrationType, UUID registrationId, RegistrationStepEnums registrationStep, UUID classifierId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RegistrationStepStatusEntity r " +
            "WHERE r.registrationType = :registrationType " +
            "AND r.registrationId = :registrationId " +
            "AND r.registrationStep = :registrationStep " +
            "AND r.classifierId = :classifierId")
    Optional<RegistrationStepStatusEntity> findForUpdateByRegistrationTypeAndRegistrationIdAndRegistrationStepAndClassifierId(
            @Param("registrationType") RegistrationTypeEnums registrationType,
            @Param("registrationId") UUID registrationId,
            @Param("registrationStep") RegistrationStepEnums registrationStep,
            @Param("classifierId") UUID classifierId);

    List<RegistrationStepStatusEntity> findByRegistrationIdAndRegistrationStepStatusEnum(UUID registrationId, RegistrationStepStatusEnums registrationStepStatusEnum);

    List<RegistrationStepStatusEntity> findByRegistrationIdAndRegistrationType(UUID registrationId, RegistrationTypeEnums registrationType);

    List<RegistrationStepStatusEntity> findByRegistrationId(UUID registrationId);

    List<RegistrationStepStatusEntity> findByRegistrationIdIn(java.util.Collection<UUID> registrationIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RegistrationStepStatusEntity r WHERE r.registrationId = :registrationId")
    List<RegistrationStepStatusEntity> findForUpdateByRegistrationId(@Param("registrationId") UUID registrationId);

    long countByRegistrationId(UUID registrationId);
}
