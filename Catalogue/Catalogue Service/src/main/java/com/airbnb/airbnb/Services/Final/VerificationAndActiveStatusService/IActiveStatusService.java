package com.airbnb.airbnb.Services.Final.VerificationAndActiveStatusService;

import com.airbnb.airbnb.Enums.ActiveStatusEnums;

import java.util.UUID;

public interface IActiveStatusService {

    public String  updatePropertyStatus(UUID hostId, UUID propertyId, ActiveStatusEnums status);

    public String changeRoomActiveStatusByRoomId(UUID hostId,UUID roomId, ActiveStatusEnums status);
    }
