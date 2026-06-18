package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.UploadImageResDTO;
import com.cloudinary.Cloudinary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImageService implements IImageService {

    private final Cloudinary cloudinary;

    @Override
    public UploadImageResDTO uploadImage(MultipartFile multipartFile){
        log.info("req came to upload an image ");
        try {
            Map data=cloudinary.uploader().upload(multipartFile.getBytes(),Map.of());
            log.info("image uploaded {}",data);
            return UploadImageResDTO.builder()
                    .imageUrl(data.get("secure_url").toString())
                    .publicId(data.get("public_id").toString())
                    .build();
        } catch (IOException e) {
            throw new RuntimeException("image failed to upload");
        }
    }

    @Override
    public Map deleteImage(String publicId){
        try {
           Map data= cloudinary.uploader().destroy(publicId,Map.of());
           return data;
        } catch (IOException e) {
            throw new RuntimeException("Unable to delete image");
        }
    }

}
