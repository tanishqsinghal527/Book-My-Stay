package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.ClassifierTypeEnums;
import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Enums.RegistrationStepStatusEnums;
import com.airbnb.airbnb.Enums.RegistrationTypeEnums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Entity
@Table(name = "registration_step_status_entity", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_reg_step",
                columnNames = {"registration_type", "registration_id", "registration_step", "classifier_id"}
        )
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class RegistrationStepStatusEntity extends BaseEntity{


    @Column(nullable = false)
    private UUID classifierId;

    // property add krte time Host is the classifier and room add krte time property is the classifier
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ClassifierTypeEnums classifierTypeEnums; // HOST, PROPERTY

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private RegistrationTypeEnums registrationType; //   ROOM, Property

    @Column(nullable = false)
    private UUID registrationId;  // propertyId, roomId

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private RegistrationStepEnums registrationStep;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStepStatusEnums registrationStepStatusEnum= RegistrationStepStatusEnums.NOT_STARTED;
}
