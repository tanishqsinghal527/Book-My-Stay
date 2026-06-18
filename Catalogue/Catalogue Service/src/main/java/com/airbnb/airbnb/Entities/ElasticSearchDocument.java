package com.airbnb.airbnb.Entities;

import com.airbnb.airbnb.Enums.PropertyTypeEnums;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Document(indexName = "property")
public class ElasticSearchDocument {

    @Id
    private UUID propertyId;

    @Field(type = FieldType.Keyword)
    private PropertyTypeEnums propertyType;

    private String propertyName;

    private String state;

    private String city;

    private String propertyDescription;

    private Double startingPricePerNight;

    private List<String> roomDescriptions;

    private List<String> propertyAmenities;

    private List<String> roomAmenities;
}
