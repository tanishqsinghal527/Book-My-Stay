package com.airbnb.airbnb.Services.Final.ElasticSearchService;

import com.airbnb.airbnb.DTO.SearchPropertyDTO;

import java.util.List;
import java.util.UUID;

public interface IElasticSearchService {

    public void addPropertyById(UUID propertyId);

    public void upsertPropertyById(UUID propertyId);

    public void deletePropertyById(UUID propertyId);

    public List<UUID> searchProperty(SearchPropertyDTO dto);
}
