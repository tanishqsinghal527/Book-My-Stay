package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;


import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddNewPropertyStep implements IStep {

    private final PropertyRepository propertyRepository;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        UUID hostId=(UUID) map.get("hostId");
        PropertyEntity property=PropertyEntity.builder()
                .hostId(hostId)
                .build();
        property=propertyRepository.save(property);
        map.put("propertyId",property.getId());
        return true;
    }
}
