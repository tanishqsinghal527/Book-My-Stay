package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.airbnb.airbnb.DTO.PropertyDTOS.PropertyImageReqDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.RoomImageReqDTO;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Entities.RoomImageEntity;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Producers.KafkaProducer;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Slf4j
@Service
public class AddRoomImages implements IRoomSteps{

    private final RoomRepository roomRepository;
    private final KafkaProducer kafkaProducer;
    private final IImageServiceGateway imageServiceGateway;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        List<RoomImageReqDTO> roomImagesUrl=(List<RoomImageReqDTO>)context.get("roomImagesURL");
        String roomThumbnailImageURL=(String) context.get("roomThumbnailImageURL");
        String roomThumbnailImagePublicId=(String) context.get("roomThumbnailImagePublicId");
        UUID roomId=(UUID)context.get("roomId");
        RoomEntity room=roomRepository.findById(roomId)
                .orElseThrow(()->new NotFoundException("Room with Id: "+roomId+" not found." ));
        UUID hostId=(UUID) context.get("hostId");
        if(!room.getProperty().getHostId().equals(hostId)){
            throw new AccessDeniedException("You are not authorise to add new room to this property");
        }
        ValidateImageResDTO thumbnailValidation=imageServiceGateway.validateImageAndPublicId(roomThumbnailImageURL,roomThumbnailImagePublicId);
        if(thumbnailValidation==null || !thumbnailValidation.isExist()){
            throw new InvalidException(thumbnailValidation!=null ? thumbnailValidation.getMessage() : "Unable to validate room thumbnail image");
        }
        checkUrl(roomImagesUrl);
        List<RoomImageEntity> images=new ArrayList<>();
        for(RoomImageReqDTO roomImageReqDTO : roomImagesUrl){
            images.add(RoomImageEntity.builder()
                            .roomImageUrl(roomImageReqDTO.getImageUrl())
                            .publicId(roomImageReqDTO.getPublicId())
                            .room(room)
                    .build());
        }
        if(room.getRoomImagesURL()==null){
            room.setRoomImagesURL(new ArrayList<>());
        }else{
            deleteImagesFromCloudinary(room.getRoomImagesURL());
        }
        if(room.getRoomThumbnailImagePublicId()!=null && !room.getRoomThumbnailImagePublicId().isBlank()){
            kafkaProducer.deleteImagesPublisher(room.getRoomThumbnailImagePublicId());
        }

        room.getRoomImagesURL().clear();
        room.getRoomImagesURL().addAll(images);
        room.setRoomThumbnailImageURL(roomThumbnailImageURL);
        room.setRoomThumbnailImagePublicId(roomThumbnailImagePublicId);
        roomRepository.save(room);
        return "Images details Added Successfully. Move to next Step";
    }

    public void checkUrl(List<RoomImageReqDTO> images){
        log.info("checking for room images url");
        for(RoomImageReqDTO image : images){
            ValidateImageResDTO res=imageServiceGateway.validateImageAndPublicId(image.getImageUrl(),image.getPublicId());
            if(res==null || !res.isExist()){
                throw new InvalidException(res!=null ? res.getMessage() : "Unable to validate room image");
            }
            log.info("for image {} res is {}",image,res);
        }
    }

    private void deleteImagesFromCloudinary(List<RoomImageEntity> images){
        for(RoomImageEntity image : images){
            if(image.getPublicId()!=null && !image.getPublicId().isBlank()){
                kafkaProducer.deleteImagesPublisher(image.getPublicId());
            }
        }
    }
}
