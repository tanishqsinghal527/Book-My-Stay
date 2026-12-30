package com.airbnb.airbnb.Services.Final.PropertyService.AddPropertySteps;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.PropertyImageReqDTO;
import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.PropertyImageEntity;
import com.airbnb.airbnb.Entities.RoomImageEntity;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Producers.KafkaProducer;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AddImagesStep implements IStep {

    private final PropertyRepository propertyRepository;
    private final KafkaProducer kafkaProducer;
    private final IImageServiceGateway imageServiceGateway;

    @Transactional
    @Override
    public boolean execute(HashMap<String, Object> map) {
        UUID propertyId=(UUID)(map.get("propertyId"));
        List<PropertyImageReqDTO> propertyImagesURL=(List<PropertyImageReqDTO>)(map.get("propertyImagesURL"));
        String thumbnailImageURL=(String) map.get("thumbnailImageURL");
        String thumbnailImagePublicId=(String) map.get("thumbnailImagePublicId");
        String licenceImageURL=(String) map.get("licenceImageURL");
        String licenceImagePublicId=(String) map.get("licenceImagePublicId");
        PropertyEntity property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new NotFoundException("Property with id : " + propertyId + " not found"));
        UUID hostId=(UUID) map.get("hostId");
        if(!property.getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to access this property");
        }
        // checking url's exist in cloudinary or not
        ValidateImageResDTO thumbnailImageValidation=imageServiceGateway.validateImageAndPublicId(thumbnailImageURL,thumbnailImagePublicId);
        if(thumbnailImageValidation==null || !thumbnailImageValidation.isExist()){
            throw new InvalidException(thumbnailImageValidation!=null ? thumbnailImageValidation.getMessage() : "Unable to validate thumbnail image");
        }
        ValidateImageResDTO licenceImageValidation=imageServiceGateway.validateImageAndPublicId(licenceImageURL,licenceImagePublicId);
        if(licenceImageValidation==null || !licenceImageValidation.isExist()){
            throw new InvalidException(licenceImageValidation!=null ? licenceImageValidation.getMessage() : "Unable to validate licence image");
        }
        checkUrl(propertyImagesURL);
        // performing task
        List<PropertyImageEntity> propertyImages=new ArrayList<>();
        for(PropertyImageReqDTO propertyImageURL : propertyImagesURL){
            PropertyImageEntity entity=PropertyImageEntity.builder()
                    .propertyImageUrl(propertyImageURL.getImageUrl())
                    .publicId(propertyImageURL.getPublicId())
                    .property(property)
                    .build();
            propertyImages.add(entity);
        }
        if(property.getPropertyImagesURL()==null){
            property.setPropertyImagesURL(new ArrayList<>());
        }else {
            deleteImagesFromCloudinary(property.getPropertyImagesURL());
        }
        if(property.getThumbnailImagePublicId()!=null && !property.getThumbnailImagePublicId().isBlank()){
            kafkaProducer.deleteImagesPublisher(property.getThumbnailImagePublicId());
        }
        if(property.getLicenceImagePublicId()!=null && !property.getLicenceImagePublicId().isBlank()){
            kafkaProducer.deleteImagesPublisher(property.getLicenceImagePublicId());
        }
        property.getPropertyImagesURL().clear();
        property.getPropertyImagesURL().addAll(propertyImages);
        property.setThumbnailImageURL(thumbnailImageURL);
        property.setThumbnailImagePublicId(thumbnailImagePublicId);
        property.setLicenceImageUrl(licenceImageURL);
        property.setLicenceImagePublicId(licenceImagePublicId);
        propertyRepository.save(property);
        return true;
    }

    private void deleteImagesFromCloudinary(List<PropertyImageEntity> images){
        for(PropertyImageEntity image : images){
            if(image.getPublicId()!=null && !image.getPublicId().isBlank()){
                kafkaProducer.deleteImagesPublisher(image.getPublicId());
            }
        }
    }

    public void checkUrl(List<PropertyImageReqDTO> images){
        log.info("checking for property images url");
        for(PropertyImageReqDTO image : images){
            ValidateImageResDTO res=imageServiceGateway.validateImageAndPublicId(image.getImageUrl(),image.getPublicId());
            if(res==null || !res.isExist()){
                throw new InvalidException(res!=null ? res.getMessage() : "Unable to validate property image");
            }
            log.info("for image {} res is {}",image,res);
        }
    }
}
