package com.airbnb.airbnb.Services.Final.PropertyService;


import com.airbnb.airbnb.Enums.RegistrationStepEnums;
import com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;

@Configuration
public class PropertyConfig {

    @Bean
    public HashMap<RegistrationStepEnums,RegistrationStepEnums> propertyStepMap(){
        HashMap<RegistrationStepEnums,RegistrationStepEnums> propertySteps= new HashMap<>();
        propertySteps.put(RegistrationStepEnums.ADD_NEW_PROPERTY,RegistrationStepEnums.TYPE);
        propertySteps.put(RegistrationStepEnums.TYPE,RegistrationStepEnums.BASIC_DETAILS);
        propertySteps.put(RegistrationStepEnums.BASIC_DETAILS,RegistrationStepEnums.ADDRESS);
        propertySteps.put(RegistrationStepEnums.ADDRESS,RegistrationStepEnums.AMENITIES);
        propertySteps.put(RegistrationStepEnums.AMENITIES,RegistrationStepEnums.IMAGES);
        return propertySteps;
    }

    @Bean
    public HashMap<String, IStep> propertyStepObject(AddAddress address,
                                                     AddAmenityStep amenityStep,
                                                     AddBasicDetails addBasicDetails,
                                                     AddImagesStep addImagesStep,
                                                     AddNewPropertyStep addNewPropertyStep,
                                                     PropertyCheckStep propertyCheckStep,
                                                     MarkStep markStep,
                                                     AddTypeStep typeSte,
                                                     PlanNextStep planNextStep,
                                                     CancelRegistration cancelRegistration,
                                                     DeleteProperty deleteProperty){
        HashMap<String,IStep> propertyStep=new HashMap<>();
        propertyStep.put("ADD_NEW_PROPERTY",addNewPropertyStep);
        propertyStep.put("TYPE",typeSte);
        propertyStep.put("ADD_AMENITY",amenityStep);
        propertyStep.put("ADDRESS",address);
        propertyStep.put("BASIC_DETAILS",addBasicDetails);
        propertyStep.put("IMAGES",addImagesStep);
        propertyStep.put("CHECK_STEP", propertyCheckStep);
        propertyStep.put("MARK_STEP",markStep);
        propertyStep.put("PLAN_NEXT_STEP",planNextStep);
        propertyStep.put("CANCEL_REGISTRATION",cancelRegistration);
        propertyStep.put("DELETE_PROPERTY",deleteProperty);
        return propertyStep;
    }
}
