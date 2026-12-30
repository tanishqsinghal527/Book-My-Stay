package com.airbnb.airbnb.Services.Final.RoomService.Steps;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.airbnb.airbnb.DTO.RoomDTOS.RoomImageReqDTO;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Entities.RoomImageEntity;
import com.airbnb.airbnb.Events.OutboxService;
import com.airbnb.airbnb.Exceptions.Exception.AccessDeniedException;
import com.airbnb.airbnb.Exceptions.Exception.InvalidException;
import com.airbnb.airbnb.Exceptions.Exception.NotFoundException;
import com.airbnb.airbnb.Gateway.IImageServiceGateway;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import com.airbnb.airbnb.Services.Final.ImageCleanupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@RequiredArgsConstructor
@Slf4j
@Service
public class AddRoomImages implements IRoomSteps {

    private static final String UPLOAD_TYPE_ROOM = "ROOM";

    private final RoomRepository roomRepository;
    private final OutboxService outboxService;
    private final IImageServiceGateway imageServiceGateway;
    private final ImageCleanupService imageCleanupService;

    @Override
    @Transactional
    public String execute(HashMap<String, Object> context) {
        @SuppressWarnings("unchecked")
        List<RoomImageReqDTO> roomImagesUrl = (List<RoomImageReqDTO>) context.get("roomImagesURL");
        String roomThumbnailImageURL = (String) context.get("roomThumbnailImageURL");
        String roomThumbnailImagePublicId = (String) context.get("roomThumbnailImagePublicId");
        UUID roomId = (UUID) context.get("roomId");

        RoomEntity room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NotFoundException("Room with Id: " + roomId + " not found."));
        UUID hostId = (UUID) context.get("hostId");
        if (!room.getProperty().getHostId().equals(hostId)) {
            throw new AccessDeniedException("You are not authorise to add new room to this property");
        }

        String uploadId = roomId.toString();
        ValidateImageResDTO thumbnailValidation = imageServiceGateway.validateImageAndPublicId(
                roomThumbnailImageURL, roomThumbnailImagePublicId, uploadId, UPLOAD_TYPE_ROOM);
        if (thumbnailValidation == null || !thumbnailValidation.isExist()) {
            throw new InvalidException(thumbnailValidation != null ? thumbnailValidation.getMessage() : "Unable to validate room thumbnail image");
        }
        checkUrl(roomImagesUrl, uploadId);

        Set<String> oldPublicIds = imageCleanupService.collectRoomImagePublicIds(room);
        Set<String> newPublicIds = new LinkedHashSet<>();
        if (roomThumbnailImagePublicId != null && !roomThumbnailImagePublicId.isBlank()) {
            newPublicIds.add(roomThumbnailImagePublicId);
        }

        List<RoomImageEntity> images = new ArrayList<>();
        for (RoomImageReqDTO roomImageReqDTO : roomImagesUrl) {
            if (roomImageReqDTO.getPublicId() != null && !roomImageReqDTO.getPublicId().isBlank()) {
                newPublicIds.add(roomImageReqDTO.getPublicId());
            }
            images.add(RoomImageEntity.builder()
                    .roomImageUrl(roomImageReqDTO.getImageUrl())
                    .publicId(roomImageReqDTO.getPublicId())
                    .room(room)
                    .build());
        }

        if (room.getRoomImagesURL() == null) {
            room.setRoomImagesURL(new ArrayList<>());
        }
        room.getRoomImagesURL().clear();
        room.getRoomImagesURL().addAll(images);
        room.setRoomThumbnailImageURL(roomThumbnailImageURL);
        room.setRoomThumbnailImagePublicId(roomThumbnailImagePublicId);
        roomRepository.save(room);

        Set<String> removedPublicIds = imageCleanupService.computeRemovedPublicIds(oldPublicIds, newPublicIds);
        for (String removedPublicId : removedPublicIds) {
            outboxService.enqueueImageDeletion(removedPublicId);
        }
        return "Images details Added Successfully. Move to next Step";
    }

    public void checkUrl(List<RoomImageReqDTO> images, String uploadId) {
        log.info("checking for room images url");
        for (RoomImageReqDTO image : images) {
            ValidateImageResDTO res = imageServiceGateway.validateImageAndPublicId(
                    image.getImageUrl(), image.getPublicId(), uploadId, UPLOAD_TYPE_ROOM);
            if (res == null || !res.isExist()) {
                throw new InvalidException(res != null ? res.getMessage() : "Unable to validate room image");
            }
            log.info("for image {} res is {}", image.getPublicId(), res.getMessage());
        }
    }
}
