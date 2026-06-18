package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.AmenityEntity;
import com.airbnb.airbnb.Enums.AmenityTypeEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AmenityRepository extends JpaRepository<AmenityEntity, UUID> {

    Optional<List<AmenityEntity>> findByAmenityType(AmenityTypeEnums amenityType);
}
