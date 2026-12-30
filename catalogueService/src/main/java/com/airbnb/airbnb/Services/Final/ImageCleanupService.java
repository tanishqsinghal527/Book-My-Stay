package com.airbnb.airbnb.Services.Final;

import com.airbnb.airbnb.Entities.PropertyEntity;
import com.airbnb.airbnb.Entities.PropertyImageEntity;
import com.airbnb.airbnb.Entities.RoomEntity;
import com.airbnb.airbnb.Entities.RoomImageEntity;
import com.airbnb.airbnb.Repository.WriteRepositories.PropertyRepository;
import com.airbnb.airbnb.Repository.WriteRepositories.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ImageCleanupService {

    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;

    public Set<String> computeRemovedPublicIds(Collection<String> oldIds, Collection<String> newIds) {
        Set<String> normalizedNew = normalizePublicIds(newIds);
        Set<String> removed = new LinkedHashSet<>();
        for (String id : normalizePublicIds(oldIds)) {
            if (!normalizedNew.contains(id)) {
                removed.add(id);
            }
        }
        return removed;
    }

    public Set<String> collectPropertyAndRoomImagePublicIds(PropertyEntity property) {
        Set<String> ids = new LinkedHashSet<>();
        if (property == null) {
            return ids;
        }
        addIfPresent(ids, property.getThumbnailImagePublicId());
        addIfPresent(ids, property.getLicenceImagePublicId());
        if (property.getPropertyImagesURL() != null) {
            for (PropertyImageEntity img : property.getPropertyImagesURL()) {
                if (img != null) {
                    addIfPresent(ids, img.getPublicId());
                }
            }
        }
        if (property.getRooms() != null) {
            for (RoomEntity room : property.getRooms()) {
                ids.addAll(collectRoomImagePublicIds(room));
            }
        }
        return ids;
    }

    public Set<String> collectRoomImagePublicIds(RoomEntity room) {
        Set<String> ids = new LinkedHashSet<>();
        if (room == null) {
            return ids;
        }
        addIfPresent(ids, room.getRoomThumbnailImagePublicId());
        if (room.getRoomImagesURL() != null) {
            for (RoomImageEntity img : room.getRoomImagesURL()) {
                if (img != null) {
                    addIfPresent(ids, img.getPublicId());
                }
            }
        }
        return ids;
    }

    public boolean isPublicIdStillReferenced(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return false;
        }
        return propertyRepository.existsByImagePublicId(publicId)
                || roomRepository.existsByImagePublicId(publicId);
    }

    private Set<String> normalizePublicIds(Collection<String> ids) {
        Set<String> normalized = new LinkedHashSet<>();
        if (ids == null) {
            return normalized;
        }
        for (String id : ids) {
            addIfPresent(normalized, id);
        }
        return normalized;
    }

    private void addIfPresent(Set<String> target, String value) {
        if (value != null && !value.isBlank()) {
            target.add(value);
        }
    }
}
