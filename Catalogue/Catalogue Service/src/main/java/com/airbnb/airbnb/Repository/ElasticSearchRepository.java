package com.airbnb.airbnb.Repository;

import com.airbnb.airbnb.Entities.ElasticSearchDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface ElasticSearchRepository extends ElasticsearchRepository<ElasticSearchDocument, UUID> {

}
