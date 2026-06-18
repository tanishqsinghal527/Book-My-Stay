package com.airbnb.airbnb.Mappers;

import com.airbnb.airbnb.Entities.ElasticSearchDocument;
import com.airbnb.airbnb.Entities.PropertyEntity;

public interface IElasticSearchMapper {

    public ElasticSearchDocument toElasticSearchDocument(PropertyEntity property);

}
