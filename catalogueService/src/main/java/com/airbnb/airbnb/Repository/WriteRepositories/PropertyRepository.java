package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.PropertyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PropertyRepository extends JpaRepository<PropertyEntity, UUID> {

    public Optional<List<PropertyEntity>> findByHostId(UUID hostId);

    @Query(value = "SELECT * FROM property WHERE property_status='ACTIVE' AND property_verification_status='VERIFIED' " +
            "ORDER BY avg_rating DESC  LIMIT 20", nativeQuery = true)
    List<PropertyEntity> findTopRatedVerifiedActiveProperties();
}
