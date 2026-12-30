package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.PropertyImageReqDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.PropertyImageEntity;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class AddImagesStep implements IStep {

    private static final String UPLOAD_TYPE_PROPERTY = "PROPERTY";

    private final PropertyRepository propertyRepository;
    private final OutboxService outboxService;
    private final IImageServiceGateway imageServiceGateway;
    private final ImageCleanupService imageCleanupService;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId = (UUID) map.get("propertyId");
        @SuppressWarnings("unchecked")
        List<PropertyImageReqDTO> propertyImagesURL = (List<PropertyImageReqDTO>) map.get("propertyImagesURL");
        String thumbnailImageURL = (String) map.get("thumbnailImageURL");
        String thumbnailImagePublicId = (String) map.get("thumbnailImagePublicId");
        String licenceImageURL = (String) map.get("licenceImageURL");
        String licenceImagePublicId = (String) map.get("licenceImagePublicId");

        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with id : " + propertyId + " not found"));
        UUID hostId = (UUID) map.get("hostId");
        if (!property.getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to access this property");
        }

        String uploadId = propertyId.toString();
        ValidateImageResDTO thumbnailImageValidation = imageServiceGateway.validateImageAndPublicId(
                thumbnailImageURL, thumbnailImagePublicId, uploadId, UPLOAD_TYPE_PROPERTY);
        if (thumbnailImageValidation == null || !thumbnailImageValidation.isExist()) {
            throw new InvalidException(thumbnailImageValidation != null ? thumbnailImageValidation.getMessage() : "Unable to validate thumbnail image");
        }
        ValidateImageResDTO licenceImageValidation = imageServiceGateway.validateImageAndPublicId(
                licenceImageURL, licenceImagePublicId, uploadId, UPLOAD_TYPE_PROPERTY);
        if (licenceImageValidation == null || !licenceImageValidation.isExist()) {
            throw new InvalidException(licenceImageValidation != null ? licenceImageValidation.getMessage() : "Unable to validate licence image");
        }
        checkUrl(propertyImagesURL, uploadId);

        Set<String> oldPublicIds = new LinkedHashSet<>();
        if (property.getThumbnailImagePublicId() != null && !property.getThumbnailImagePublicId().isBlank()) {
            oldPublicIds.add(property.getThumbnailImagePublicId());
        }
        if (property.getLicenceImagePublicId() != null && !property.getLicenceImagePublicId().isBlank()) {
            oldPublicIds.add(property.getLicenceImagePublicId());
        }
        if (property.getPropertyImagesURL() != null) {
            for (PropertyImageEntity oldImg : property.getPropertyImagesURL()) {
                if (oldImg != null && oldImg.getPublicId() != null && !oldImg.getPublicId().isBlank()) {
                    oldPublicIds.add(oldImg.getPublicId());
                }
            }
        }

        Set<String> newPublicIds = new LinkedHashSet<>();
        if (thumbnailImagePublicId != null && !thumbnailImagePublicId.isBlank()) {
            newPublicIds.add(thumbnailImagePublicId);
        }
        if (licenceImagePublicId != null && !licenceImagePublicId.isBlank()) {
            newPublicIds.add(licenceImagePublicId);
        }

        List<PropertyImageEntity> propertyImages = new ArrayList<>();
        for (PropertyImageReqDTO propertyImageURL : propertyImagesURL) {
            if (propertyImageURL.getPublicId() != null && !propertyImageURL.getPublicId().isBlank()) {
                newPublicIds.add(propertyImageURL.getPublicId());
            }
            PropertyImageEntity entity = PropertyImageEntity.builder()
                    .propertyImageUrl(propertyImageURL.getImageUrl())
                    .publicId(propertyImageURL.getPublicId())
                    .property(property)
                    .build();
            propertyImages.add(entity);
        }

        if (property.getPropertyImagesURL() == null) {
            property.setPropertyImagesURL(new ArrayList<>());
        }
        property.getPropertyImagesURL().clear();
        property.getPropertyImagesURL().addAll(propertyImages);
        property.setThumbnailImageURL(thumbnailImageURL);
        property.setThumbnailImagePublicId(thumbnailImagePublicId);
        property.setLicenceImageUrl(licenceImageURL);
        property.setLicenceImagePublicId(licenceImagePublicId);
        property.bumpVersion();
        propertyRepository.save(property);

        Set<String> removedPublicIds = imageCleanupService.computeRemovedPublicIds(oldPublicIds, newPublicIds);
        for (String removedPublicId : removedPublicIds) {
            outboxService.enqueueImageDeletion(removedPublicId);
        }
        return true;
    }

    public void checkUrl(List<PropertyImageReqDTO> images, String uploadId) {
        log.info("checking for property images url");
        for (PropertyImageReqDTO image : images) {
            ValidateImageResDTO res = imageServiceGateway.validateImageAndPublicId(
                    image.getImageUrl(), image.getPublicId(), uploadId, UPLOAD_TYPE_PROPERTY);
            if (res == null || !res.isExist()) {
                throw new InvalidException(res != null ? res.getMessage() : "Unable to validate property image");
            }
            log.info("for image {} res is {}", image.getPublicId(), res.getMessage());
        }
    }
}
