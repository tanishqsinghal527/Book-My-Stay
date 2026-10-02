package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.UploadImageReqDTO;
import com.ImageService.ImageService.DTO.UploadImageResDTO;
import com.ImageService.ImageService.Entities.ImageEntity;
import com.ImageService.ImageService.Exceptions.NotFoundException;
import com.ImageService.ImageService.Repository.ImageRepo;
import com.ImageService.ImageService.Utility.IImageUtility;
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
    private final IImageUtility imageUtility;
    private final ImageRepo imageRepo;

    private String getHash(MultipartFile file){
        return imageUtility.calculateHash(file);
    }

    @Override
    public UploadImageResDTO uploadImage(UploadImageReqDTO dto){
        String fileHash=getHash(dto.getMultipartFile());
        ImageEntity image= imageRepo.findByFileHashAndUploadIdAndUploadType(fileHash,dto.getUploadId(),dto.getUploadType());
        if(image!=null){
            return UploadImageResDTO.builder()
                    .publicId(image.getPublicId())
                    .imageUrl(image.getImageUrl())
                    .build();
        }
        log.info("req came to upload an image ");
        try {
            Map data=cloudinary.uploader().upload(dto.getMultipartFile().getBytes(),Map.of());
            String publicId=data.get("public_id").toString();
            String secureUrl=data.get("secure_url").toString();
            log.info("image uploaded {}",data);
            ImageEntity entity=ImageEntity.builder()
                    .fileHash(fileHash)
                    .uploadId(dto.getUploadId())
                    .uploadType(dto.getUploadType())
                    .publicId(publicId)
                    .imageUrl(secureUrl)
                    .build();
            imageRepo.save(entity);
            return UploadImageResDTO.builder()
                    .imageUrl(secureUrl)
                    .publicId(publicId)
                    .build();
        } catch (IOException e) {
            throw new RuntimeException("image failed to upload");
        }
    }

    @Override
    public Map deleteImage(String publicId){
        ImageEntity image= imageRepo.findByPublicId(publicId);
        if(image==null){
            throw  new NotFoundException("Image with publicId "+publicId+" not found");
        }
        try {
           Map data= cloudinary.uploader().destroy(publicId,Map.of());
           imageRepo.delete(image);
           return data;
        } catch (IOException e) {
            throw new RuntimeException("Unable to delete image");
        }
    }

}
