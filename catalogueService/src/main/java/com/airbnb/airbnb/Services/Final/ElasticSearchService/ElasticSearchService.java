package com.airbnb.airbnb.Services.Final.ElasticSearchService;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import com.airbnb.airbnb.DTO.SearchPropertyDTO;
import com.airbnb.airbnb.Entities.ElasticSearchDocument;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.airbnb.airbnb.Enums.VerificationStatusEnums;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Mappers.ElasticSearchMapper;
import com.airbnb.airbnb.Repository.ElasticSearchRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ElasticSearchService implements IElasticSearchService {

    private final ElasticSearchRepository elasticSearchRepository;
    private final PropertyRepository propertyRepository;
    private final ElasticSearchMapper elasticSearchMapper;
    private final ElasticsearchOperations elasticsearchOperations;

    @Transactional(readOnly = true)
    @Override
    public void addPropertyById(UUID propertyId) {
        upsertPropertyById(propertyId);
    }

    @Transactional(readOnly = true)
    @Override
    public void upsertPropertyById(UUID propertyId) {
        PropertyEntity property = propertyRepository.findById(propertyId).orElse(null);
        if (property == null
                || property.getPropertyVerificationStatus() != VerificationStatusEnums.VERIFIED
                || property.getPropertyStatus() != ActiveStatusEnums.ACTIVE) {
            log.info("Property {} not eligible for search; removing from Elasticsearch", propertyId);
            elasticSearchRepository.deleteById(propertyId);
            return;
        }
        ElasticSearchDocument document = elasticSearchMapper.toElasticSearchDocument(property);
        if (document == null) {
            log.info("Property {} has no eligible active verified rooms; removing from Elasticsearch", propertyId);
            elasticSearchRepository.deleteById(propertyId);
            return;
        }
        elasticSearchRepository.save(document);
        log.info("Upserted property {} in Elasticsearch successfully", propertyId);
    }

    @Override
    public void deletePropertyById(UUID propertyId) {
        elasticSearchRepository.deleteById(propertyId);
        log.info("Deleted property {} from Elasticsearch successfully", propertyId);
    }

    @Override
    public List<UUID> searchProperty(SearchPropertyDTO dto) {
        if (dto.getPageNumber() < 0) {
            throw new IllegalArgumentException("pageNumber must be greater than or equal to 0");
        }
        if (dto.getMaxPricePerNight() != null && dto.getMaxPricePerNight() <= 0) {
            throw new IllegalArgumentException("maxPricePerNight must be greater than 0");
        }
        NativeQuery nativeQuery = buildSearchQuery(dto);
        log.info(nativeQuery.toString());
        SearchHits<ElasticSearchDocument> documents=elasticsearchOperations.search(nativeQuery,ElasticSearchDocument.class);
        List<UUID> propertyIds=new ArrayList<>();
        for(SearchHit<ElasticSearchDocument> document:documents){
//            log.info("hi "+document.getContent().getPropertyId()+" "+document.getContent().ge());
            ElasticSearchDocument propertyDoc=document.getContent();
            propertyIds.add(propertyDoc.getPropertyId());
        }
        return propertyIds;
    }

    private NativeQuery buildSearchQuery(SearchPropertyDTO dto) {
        log.info("req came to build search query");
        BoolQuery.Builder boolQuery = new BoolQuery.Builder();

        // PROPERTY TYPE FILTER
        if(dto.getPropertyType() != null) {
            log.info("yes ");
            boolQuery.filter(f -> f.term(t -> t
                    .field("propertyType")
                    .value(dto.getPropertyType().name())
            ));
        }

        // STATE FILTER
        if(dto.getState() != null &&
                !dto.getState().isBlank()) {

            boolQuery.filter(f -> f.term(t -> t
                    .field("state.keyword")
                    .value(dto.getState())
            ));
        }

        // CITY FILTER
        if(dto.getCity() != null &&
                !dto.getCity().isBlank()) {

            boolQuery.filter(f -> f.term(t -> t
                    .field("city.keyword")
                    .value(dto.getCity())
            ));
        }

        // GLOBAL SEARCH TERM
        if(dto.getSearchTerm() != null &&
                !dto.getSearchTerm().isBlank()) {
            log.info("search term is: "+dto.getSearchTerm());
            BoolQuery.Builder searchQuery = new BoolQuery.Builder();

            // TEXT SEARCH
            searchQuery.should(s -> s.multiMatch(mm -> mm
                    .query(dto.getSearchTerm())
                    .fields(
                            "propertyName",
                            "propertyDescription",
                            "propertyAmenities",
                            "roomAmenities",
                            "roomDescriptions"
                    )
            ));

            // PROPERTY ID SEARCH
            searchQuery.should(s -> s.term(t -> t
                    .field("propertyId.keyword")
                    .value(dto.getSearchTerm())
            ));

            // AT LEAST ONE SHOULD MATCH
            searchQuery.minimumShouldMatch("1");

            boolQuery.must(searchQuery.build()._toQuery());
        }

        // Exclude documents without a valid positive starting price
        boolQuery.filter(f -> f.range(r -> r
                .number(n -> n
                        .field("startingPricePerNight")
                        .gt(0.0)
                )
        ));

        // PRICE PER NIGHT RANGE
        if (dto.getMaxPricePerNight() != null) {

            boolQuery.filter(f -> f.range(r -> r
                    .number(n -> n
                            .field("startingPricePerNight")
                            .lte(dto.getMaxPricePerNight())
                    )
            ));
        }

        return NativeQuery.builder()
                .withQuery(boolQuery.build()._toQuery())
                .withPageable(
                        PageRequest.of(
                                dto.getPageNumber(),
                                10
                        )
                )
                .build();
    }
}
