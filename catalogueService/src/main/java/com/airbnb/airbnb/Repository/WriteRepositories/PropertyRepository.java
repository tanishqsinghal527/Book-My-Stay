package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.PropertyEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PropertyRepository extends JpaRepository<PropertyEntity, UUID> {

    public Optional<List<PropertyEntity>> findByHostId(UUID hostId);

    @Query("SELECT p FROM PropertyEntity p " +
            "WHERE p.propertyStatus = com.airbnb.airbnb.Enums.ActiveStatusEnums.ACTIVE " +
            "AND p.propertyVerificationStatus = com.airbnb.airbnb.Enums.VerificationStatusEnums.VERIFIED " +
            "AND EXISTS (SELECT 1 FROM RoomEntity r WHERE r.property = p " +
            "AND r.activeStatusEnums = com.airbnb.airbnb.Enums.ActiveStatusEnums.ACTIVE " +
            "AND r.roomVerificationStatus = com.airbnb.airbnb.Enums.VerificationStatusEnums.VERIFIED) " +
            "ORDER BY p.avgRating DESC")
    List<PropertyEntity> findTopRatedVerifiedActiveProperties(Pageable pageable);

    @Query("SELECT COUNT(p) > 0 FROM PropertyEntity p " +
            "LEFT JOIN p.propertyImagesURL img " +
            "WHERE p.thumbnailImagePublicId = :publicId " +
            "OR p.licenceImagePublicId = :publicId " +
            "OR img.publicId = :publicId")
    boolean existsByImagePublicId(@Param("publicId") String publicId);
}
