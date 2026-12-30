package com.airbnb.airbnb.Repository.WriteRepositories;

import com.airbnb.airbnb.Entities.PropertyEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PropertyRepository extends JpaRepository<PropertyEntity, UUID> {

    public Optional<List<PropertyEntity>> findByHostId(UUID hostId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PropertyEntity p WHERE p.id = :propertyId")
    Optional<PropertyEntity> findByIdForUpdate(@Param("propertyId") UUID propertyId);

    @Query("SELECT p FROM PropertyEntity p " +
            "WHERE p.propertyStatus = com.airbnb.airbnb.Enums.ActiveStatusEnums.ACTIVE " +
            "AND p.propertyVerificationStatus = com.airbnb.airbnb.Enums.VerificationStatusEnums.VERIFIED " +
            "AND EXISTS (SELECT 1 FROM RoomEntity r WHERE r.property = p " +
            "AND r.activeStatusEnums = com.airbnb.airbnb.Enums.ActiveStatusEnums.ACTIVE " +
            "AND r.roomVerificationStatus = com.airbnb.airbnb.Enums.VerificationStatusEnums.VERIFIED " +
            "AND r.pricePerNight > 0) " +
            "ORDER BY p.avgRating DESC, p.id ASC")
    List<PropertyEntity> findTopRatedVerifiedActiveProperties(Pageable pageable);

    @Query("SELECT COUNT(p) > 0 FROM PropertyEntity p " +
            "LEFT JOIN p.propertyImagesURL img " +
            "WHERE p.thumbnailImagePublicId = :publicId " +
            "OR p.licenceImagePublicId = :publicId " +
            "OR img.publicId = :publicId")
    boolean existsByImagePublicId(@Param("publicId") String publicId);
}
