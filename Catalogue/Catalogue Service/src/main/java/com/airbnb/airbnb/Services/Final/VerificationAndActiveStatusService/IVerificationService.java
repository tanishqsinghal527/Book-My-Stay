package com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService;

import com.airbnb.airbnb.Enums.VerificationStatusEnums;

import java.util.UUID;

public interface IVerificationService {

    public void changePropertyVerificationStatus(UUID propertyId, VerificationStatusEnums status);

    public String changeRoomVerificationStatus(UUID roomId, VerificationStatusEnums verificationStatus);
}
