package com.airbnb.airbnb.Controllers;

import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Services.Final.RegistrationStepStatusService.IRegistrationStepStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/catalogue")
public class PropertyRegistrationController {

    private final IRegistrationStepStatusService registrationStepStatusService;

    @GetMapping("/registration/{registrationId}")
    public RegistrationStepEnums getNextRegistrationStep(@PathVariable UUID registrationId){
        return registrationStepStatusService.getNextRegistrationStep(registrationId);
    }
}
